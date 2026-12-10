package com.ifgoiano.cinemafirebase.service;

import com.ifgoiano.cinemafirebase.dto.request.CompraRequest;
import com.ifgoiano.cinemafirebase.dto.request.ItemCompraRequest;
import com.ifgoiano.cinemafirebase.exception.ApiException;
import com.ifgoiano.cinemafirebase.model.Assento;
import com.ifgoiano.cinemafirebase.model.Cliente;
import com.ifgoiano.cinemafirebase.model.Cupom;
import com.ifgoiano.cinemafirebase.model.Filme;
import com.ifgoiano.cinemafirebase.model.Ingresso;
import com.ifgoiano.cinemafirebase.model.RegrasCinema;
import com.ifgoiano.cinemafirebase.model.Sala;
import com.ifgoiano.cinemafirebase.model.Sessao;
import com.ifgoiano.cinemafirebase.repository.AssentoRepository;
import com.ifgoiano.cinemafirebase.repository.Banco;
import com.ifgoiano.cinemafirebase.repository.ClienteRepository;
import com.ifgoiano.cinemafirebase.repository.CupomRepository;
import com.ifgoiano.cinemafirebase.repository.FilmeRepository;
import com.ifgoiano.cinemafirebase.repository.IngressoRepository;
import com.ifgoiano.cinemafirebase.repository.SalaRepository;
import com.ifgoiano.cinemafirebase.repository.SessaoRepository;
import com.ifgoiano.cinemafirebase.security.Usuario;
import com.ifgoiano.cinemafirebase.service.regra.Agenda;
import com.ifgoiano.cinemafirebase.service.regra.Precificacao;
import com.ifgoiano.cinemafirebase.util.Mapeador;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

import java.time.Duration;
import java.time.Instant;
import java.time.Period;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.UUID;

@Service
@RequiredArgsConstructor
public class IngressoService {

    private final Banco banco;
    private final IngressoRepository ingressos;
    private final SessaoRepository sessoes;
    private final SalaRepository salas;
    private final FilmeRepository filmes;
    private final ClienteRepository clientes;
    private final CupomRepository cupons;
    private final AssentoRepository assentos;
    private final RemoteConfigService config;
    private final NotificacaoService notificacoes;

    /** Venda atomica: se qualquer regra falhar, nenhum assento, cupom ou ponto e alterado. */
    public List<Ingresso> comprar(CompraRequest compra, Usuario usuario) {
        RegrasCinema regras = config.regras();
        String clienteId = usuario.equipe() && compra.clienteId() != null && !compra.clienteId().isBlank()
                ? compra.clienteId() : usuario.uid();
        List<String> codigos = compra.itens().stream().map(ItemCompraRequest::assento).toList();
        if (codigos.size() > regras.maxIngressosPorCompra()) {
            throw ApiException.regra("Limite de " + regras.maxIngressosPorCompra() + " ingressos por compra");
        }
        if (new HashSet<>(codigos).size() != codigos.size()) {
            throw ApiException.invalido("Assento repetido na compra");
        }

        String codigoCupom = compra.cupom() == null || compra.cupom().isBlank() ? null
                : compra.cupom().trim().toUpperCase();
        String compraId = UUID.randomUUID().toString();

        List<Ingresso> emitidos = banco.transacao(tx -> {
            Instant agora = Instant.now();
            Sessao sessao = sessoes.buscar(tx, compra.sessaoId());
            Filme filme = filmes.buscar(tx, sessao.filmeId());
            Sala sala = salas.buscar(tx, sessao.salaId());
            Cliente cliente = clientes.buscar(tx, clienteId);
            Cupom cupom = codigoCupom == null ? null : cupons.buscar(tx, codigoCupom);

            if (sessao.status() != Sessao.Status.ABERTA) {
                throw ApiException.regra("Sessao nao esta aberta para vendas");
            }
            if (agora.isAfter(sessao.inicio().plus(Duration.ofMinutes(regras.minutosToleranciaVenda())))) {
                throw ApiException.regra("Vendas encerradas para esta sessao");
            }
            validarClassificacao(filme, cliente, sessao);
            if (cupom != null && !cupom.utilizavel(agora)) {
                throw ApiException.regra("Cupom inativo, vencido ou esgotado");
            }
            if (!sala.assentos().containsAll(codigos)) {
                throw ApiException.invalido("Assento inexistente nesta sala");
            }
            for (String codigo : codigos) {
                var existente = assentos.procurar(tx, sessao.id(), codigo);
                if (existente.isPresent() && !existente.get().disponivelPara(clienteId, agora)) {
                    throw ApiException.conflito("Assento " + codigo + " ja esta ocupado");
                }
            }

            List<Ingresso> novos = new ArrayList<>();
            long total = 0;
            for (ItemCompraRequest item : compra.itens()) {
                if (item.tipo() == Ingresso.Tipo.MEIA
                        && (item.documentoMeia() == null || item.documentoMeia().isBlank())) {
                    throw ApiException.regra("Meia-entrada exige o documento comprobatorio");
                }
                long valor = Precificacao.calcular(sessao.precoCentavos(), sala.tipo().getPercentualPreco(),
                        item.tipo(), sessao.inicio().atZone(Agenda.FUSO).getDayOfWeek(),
                        regras.descontoMeiaPercentual(), regras.descontoQuartaPercentual(),
                        cupom == null ? 0 : cupom.percentual());
                Ingresso ingresso = Ingresso.builder()
                        .id(ingressos.novoId())
                        .codigo(UUID.randomUUID().toString())
                        .compraId(compraId)
                        .sessaoId(sessao.id())
                        .filmeId(filme.id())
                        .filmeTitulo(filme.titulo())
                        .salaNome(sala.nome())
                        .inicioSessao(sessao.inicio())
                        .assento(item.assento())
                        .clienteId(clienteId)
                        .tipo(item.tipo())
                        .documentoMeia(item.documentoMeia())
                        .valorCentavos(valor)
                        .cupom(codigoCupom)
                        .status(Ingresso.Status.ATIVO)
                        .criadoEm(agora)
                        .build();
                ingressos.criar(tx, ingresso);
                assentos.salvar(tx, sessao.id(), vendido(item.assento(), clienteId, ingresso.id()));
                novos.add(ingresso);
                total += valor;
            }
            sessoes.somarAssentosVendidos(tx, sessao.id(), novos.size());
            clientes.somarPontos(tx, clienteId, Precificacao.pontos(total));
            if (cupom != null) {
                cupons.registrarUso(tx, codigoCupom);
            }
            return novos;
        });

        notificacoes.notificarCliente(clienteId, "Compra confirmada",
                emitidos.size() + " ingresso(s) para " + emitidos.getFirst().filmeTitulo());
        return emitidos;
    }

    private static Assento vendido(String codigo, String clienteId, String ingressoId) {
        return Assento.builder()
                .id(codigo)
                .status(Assento.Situacao.VENDIDO)
                .clienteId(clienteId)
                .ingressoId(ingressoId)
                .build();
    }

    private void validarClassificacao(Filme filme, Cliente cliente, Sessao sessao) {
        int minima = filme.classificacao().getIdade();
        if (minima < 16) {
            return;
        }
        if (cliente.dataNascimento() == null) {
            throw ApiException.regra("Informe a data de nascimento no perfil para filmes " + minima + "+");
        }
        var dia = sessao.inicio().atZone(Agenda.FUSO).toLocalDate();
        if (Period.between(cliente.dataNascimento(), dia).getYears() < minima) {
            throw ApiException.regra("Idade abaixo da classificacao indicativa (" + minima + " anos)");
        }
    }

    public List<Ingresso> listar(String sessaoId, String clienteId, Usuario usuario) {
        return ingressos.listar(usuario.equipe() ? clienteId : usuario.uid(), sessaoId);
    }

    public Ingresso buscar(String id, Usuario usuario) {
        Ingresso ingresso = ingressos.buscar(id);
        exigirDono(ingresso, usuario);
        return ingresso;
    }

    private void exigirDono(Ingresso ingresso, Usuario usuario) {
        if (!usuario.equipe() && !ingresso.clienteId().equals(usuario.uid())) {
            throw ApiException.proibido("Este ingresso pertence a outro cliente");
        }
    }

    public Ingresso trocarAssento(String id, String novo, Usuario usuario) {
        banco.transacao(tx -> {
            Instant agora = Instant.now();
            Ingresso ingresso = ingressos.buscar(tx, id);
            exigirDono(ingresso, usuario);
            Sessao sessao = sessoes.buscar(tx, ingresso.sessaoId());
            Sala sala = salas.buscar(tx, sessao.salaId());
            var destino = assentos.procurar(tx, sessao.id(), novo);

            if (ingresso.status() != Ingresso.Status.ATIVO || !sessao.inicio().isAfter(agora)) {
                throw ApiException.regra("So e possivel trocar o assento de ingresso ativo antes da sessao");
            }
            if (!sala.assentos().contains(novo)) {
                throw ApiException.invalido("Assento inexistente nesta sala");
            }
            if (destino.isPresent() && !destino.get().disponivelPara(ingresso.clienteId(), agora)) {
                throw ApiException.conflito("Assento " + novo + " ja esta ocupado");
            }
            assentos.excluir(tx, sessao.id(), ingresso.assento());
            assentos.salvar(tx, sessao.id(), vendido(novo, ingresso.clienteId(), id));
            ingressos.atualizar(tx, id, Map.of("assento", novo));
            return null;
        });
        return buscar(id, usuario);
    }

    public Ingresso cancelar(String id, Usuario usuario) {
        int horas = config.regras().horasLimiteCancelamento();
        Ingresso atual = buscar(id, usuario);
        Instant limite = atual.inicioSessao().minus(Duration.ofHours(usuario.admin() ? 0 : horas));
        if (!Instant.now().isBefore(limite)) {
            throw ApiException.regra("Cancelamento permitido somente ate " + horas + "h antes da sessao");
        }
        estornar(id);
        return buscar(id, usuario);
    }

    public void estornarSessao(Sessao sessao) {
        ingressos.ativosDaSessao(sessao.id()).forEach(ingresso -> {
            estornar(ingresso.id());
            notificacoes.notificarCliente(ingresso.clienteId(), "Sessao cancelada",
                    "A sessao de " + sessao.filmeTitulo() + " foi cancelada e seu ingresso estornado.");
        });
    }

    /** Libera o assento e devolve os pontos. O uso do cupom nao e devolvido. */
    private void estornar(String id) {
        banco.transacao(tx -> {
            Ingresso ingresso = ingressos.buscar(tx, id);
            if (ingresso.status() != Ingresso.Status.ATIVO) {
                throw ApiException.conflito("Ingresso ja utilizado ou cancelado");
            }
            boolean clienteExiste = clientes.existe(tx, ingresso.clienteId());
            ingressos.atualizar(tx, id, Map.of("status", Ingresso.Status.CANCELADO.name(),
                    "canceladoEm", Mapeador.paraFirestore(Instant.now())));
            assentos.excluir(tx, ingresso.sessaoId(), ingresso.assento());
            sessoes.somarAssentosVendidos(tx, ingresso.sessaoId(), -1);
            if (clienteExiste) {
                clientes.somarPontos(tx, ingresso.clienteId(), -Precificacao.pontos(ingresso.valorCentavos()));
            }
            return null;
        });
    }

    /** Check-in na portaria: cada codigo so entra uma vez, dentro da janela da sessao. */
    public Ingresso validar(String codigo) {
        int antecedencia = config.regras().minutosCheckinAntecedencia();
        String id = ingressos.idPorCodigo(codigo)
                .orElseThrow(() -> ApiException.naoEncontrado("Codigo de ingresso invalido"));
        banco.transacao(tx -> {
            Ingresso ingresso = ingressos.buscar(tx, id);
            Sessao sessao = sessoes.buscar(tx, ingresso.sessaoId());
            Instant agora = Instant.now();
            if (ingresso.status() != Ingresso.Status.ATIVO) {
                throw ApiException.conflito("Ingresso " + ingresso.status().name().toLowerCase());
            }
            if (agora.isBefore(sessao.inicio().minus(Duration.ofMinutes(antecedencia)))
                    || agora.isAfter(sessao.fim())) {
                throw ApiException.regra("Entrada liberada de " + antecedencia + " min antes ate o fim da sessao");
            }
            ingressos.atualizar(tx, id, Map.of("status", Ingresso.Status.UTILIZADO.name(),
                    "utilizadoEm", Mapeador.paraFirestore(agora)));
            return null;
        });
        return ingressos.buscar(id);
    }

    public void excluir(String id) {
        if (ingressos.buscar(id).status() != Ingresso.Status.CANCELADO) {
            throw ApiException.conflito("Somente ingressos cancelados podem ser excluidos");
        }
        ingressos.excluir(id);
    }
}
