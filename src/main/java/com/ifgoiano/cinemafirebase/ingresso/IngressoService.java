package com.ifgoiano.cinemafirebase.ingresso;

import com.google.cloud.firestore.CollectionReference;
import com.google.cloud.firestore.DocumentReference;
import com.google.cloud.firestore.FieldValue;
import com.google.cloud.firestore.Query;
import com.ifgoiano.cinemafirebase.cliente.Cliente;
import com.ifgoiano.cinemafirebase.comum.ApiException;
import com.ifgoiano.cinemafirebase.comum.Banco;
import com.ifgoiano.cinemafirebase.comum.Mapeador;
import com.ifgoiano.cinemafirebase.config.RegrasCinema;
import com.ifgoiano.cinemafirebase.config.RemoteConfigService;
import com.ifgoiano.cinemafirebase.cupom.Cupom;
import com.ifgoiano.cinemafirebase.filme.Filme;
import com.ifgoiano.cinemafirebase.notificacao.NotificacaoService;
import com.ifgoiano.cinemafirebase.sala.Sala;
import com.ifgoiano.cinemafirebase.seguranca.Usuario;
import com.ifgoiano.cinemafirebase.sessao.Assento;
import com.ifgoiano.cinemafirebase.sessao.Sessao;
import com.ifgoiano.cinemafirebase.sessao.SessaoService;
import org.springframework.stereotype.Service;

import java.time.Duration;
import java.time.Instant;
import java.time.Period;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.UUID;

@Service
public class IngressoService {

    private final Banco banco;
    private final RemoteConfigService config;
    private final NotificacaoService notificacoes;

    public IngressoService(Banco banco, RemoteConfigService config, NotificacaoService notificacoes) {
        this.banco = banco;
        this.config = config;
        this.notificacoes = notificacoes;
    }

    private CollectionReference ingressos() {
        return banco.colecao("ingressos");
    }

    private DocumentReference assento(String sessaoId, String codigo) {
        return banco.colecao("sessoes").document(sessaoId).collection("assentos").document(codigo);
    }

    /** Venda atomica: se qualquer regra falhar, nenhum assento, cupom ou ponto e alterado. */
    public List<Ingresso> comprar(IngressoController.Compra compra, Usuario usuario) {
        RegrasCinema regras = config.regras();
        String clienteId = usuario.equipe() && compra.clienteId() != null && !compra.clienteId().isBlank()
                ? compra.clienteId() : usuario.uid();
        List<String> codigos = compra.itens().stream().map(IngressoController.Item::assento).toList();
        if (codigos.size() > regras.maxIngressosPorCompra()) {
            throw ApiException.regra("Limite de " + regras.maxIngressosPorCompra() + " ingressos por compra");
        }
        if (new HashSet<>(codigos).size() != codigos.size()) {
            throw ApiException.invalido("Assento repetido na compra");
        }

        var sessaoRef = banco.colecao("sessoes").document(compra.sessaoId());
        var clienteRef = banco.colecao("clientes").document(clienteId);
        String codigoCupom = compra.cupom() == null || compra.cupom().isBlank() ? null
                : compra.cupom().trim().toUpperCase();
        String compraId = UUID.randomUUID().toString();

        List<Ingresso> emitidos = banco.transacao(tx -> {
            Instant agora = Instant.now();
            Sessao sessao = Banco.exigir(tx.get(sessaoRef).get(), Sessao.class, "Sessao");
            Filme filme = Banco.exigir(tx.get(banco.colecao("filmes").document(sessao.filmeId())).get(),
                    Filme.class, "Filme");
            Sala sala = Banco.exigir(tx.get(banco.colecao("salas").document(sessao.salaId())).get(),
                    Sala.class, "Sala");
            Cliente cliente = Banco.exigir(tx.get(clienteRef).get(), Cliente.class, "Cliente");
            Cupom cupom = codigoCupom == null ? null : Banco.exigir(
                    tx.get(banco.colecao("cupons").document(codigoCupom)).get(), Cupom.class, "Cupom");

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
                var existente = Banco.ler(tx.get(assento(sessao.id(), codigo)).get(), Assento.class);
                if (existente.isPresent() && !existente.get().disponivelPara(clienteId, agora)) {
                    throw ApiException.conflito("Assento " + codigo + " ja esta ocupado");
                }
            }

            List<Ingresso> novos = new ArrayList<>();
            long total = 0;
            for (IngressoController.Item item : compra.itens()) {
                if (item.tipo() == Ingresso.Tipo.MEIA
                        && (item.documentoMeia() == null || item.documentoMeia().isBlank())) {
                    throw ApiException.regra("Meia-entrada exige o documento comprobatorio");
                }
                long valor = Precificacao.calcular(sessao.precoCentavos(), sala.tipo().percentualPreco(), item.tipo(),
                        sessao.inicio().atZone(SessaoService.FUSO).getDayOfWeek(), regras.descontoMeiaPercentual(),
                        regras.descontoQuartaPercentual(), cupom == null ? 0 : cupom.percentual());
                var ref = ingressos().document();
                Ingresso ingresso = new Ingresso(ref.getId(), UUID.randomUUID().toString(), compraId, sessao.id(),
                        filme.id(), filme.titulo(), sala.nome(), sessao.inicio(), item.assento(), clienteId,
                        item.tipo(), item.documentoMeia(), valor, codigoCupom, Ingresso.Status.ATIVO, agora,
                        null, null);
                tx.create(ref, Mapeador.paraMapa(ingresso));
                tx.set(assento(sessao.id(), item.assento()), Mapeador.paraMapa(
                        new Assento(item.assento(), Assento.Situacao.VENDIDO, clienteId, null, ref.getId())));
                novos.add(ingresso);
                total += valor;
            }
            tx.update(sessaoRef, "assentosVendidos", FieldValue.increment(novos.size()));
            tx.update(clienteRef, "pontos", FieldValue.increment(Precificacao.pontos(total)));
            if (cupom != null) {
                tx.update(banco.colecao("cupons").document(codigoCupom), "usos", FieldValue.increment(1));
            }
            return novos;
        });

        notificacoes.notificarCliente(clienteId, "Compra confirmada",
                emitidos.size() + " ingresso(s) para " + emitidos.getFirst().filmeTitulo());
        return emitidos;
    }

    private void validarClassificacao(Filme filme, Cliente cliente, Sessao sessao) {
        int minima = filme.classificacao().idade();
        if (minima < 16) {
            return;
        }
        if (cliente.dataNascimento() == null) {
            throw ApiException.regra("Informe a data de nascimento no perfil para filmes " + minima + "+");
        }
        var dia = sessao.inicio().atZone(SessaoService.FUSO).toLocalDate();
        if (Period.between(cliente.dataNascimento(), dia).getYears() < minima) {
            throw ApiException.regra("Idade abaixo da classificacao indicativa (" + minima + " anos)");
        }
    }

    public List<Ingresso> listar(String sessaoId, String clienteId, Usuario usuario) {
        String dono = usuario.equipe() ? clienteId : usuario.uid();
        Query consulta = ingressos();
        if (dono != null) {
            consulta = consulta.whereEqualTo("clienteId", dono).orderBy("criadoEm", Query.Direction.DESCENDING);
        } else if (sessaoId != null) {
            consulta = consulta.whereEqualTo("sessaoId", sessaoId);
        }
        return banco.listar(consulta.limit(200), Ingresso.class).stream()
                .filter(i -> sessaoId == null || i.sessaoId().equals(sessaoId))
                .toList();
    }

    public Ingresso buscar(String id, Usuario usuario) {
        Ingresso ingresso = banco.exigir(ingressos().document(id), Ingresso.class, "Ingresso");
        exigirDono(ingresso, usuario);
        return ingresso;
    }

    private void exigirDono(Ingresso ingresso, Usuario usuario) {
        if (!usuario.equipe() && !ingresso.clienteId().equals(usuario.uid())) {
            throw ApiException.proibido("Este ingresso pertence a outro cliente");
        }
    }

    public Ingresso trocarAssento(String id, String novo, Usuario usuario) {
        var ref = ingressos().document(id);
        banco.transacao(tx -> {
            Instant agora = Instant.now();
            Ingresso ingresso = Banco.exigir(tx.get(ref).get(), Ingresso.class, "Ingresso");
            exigirDono(ingresso, usuario);
            Sessao sessao = Banco.exigir(tx.get(banco.colecao("sessoes").document(ingresso.sessaoId())).get(),
                    Sessao.class, "Sessao");
            Sala sala = Banco.exigir(tx.get(banco.colecao("salas").document(sessao.salaId())).get(),
                    Sala.class, "Sala");
            var destino = Banco.ler(tx.get(assento(sessao.id(), novo)).get(), Assento.class);

            if (ingresso.status() != Ingresso.Status.ATIVO || !sessao.inicio().isAfter(agora)) {
                throw ApiException.regra("So e possivel trocar o assento de ingresso ativo antes da sessao");
            }
            if (!sala.assentos().contains(novo)) {
                throw ApiException.invalido("Assento inexistente nesta sala");
            }
            if (destino.isPresent() && !destino.get().disponivelPara(ingresso.clienteId(), agora)) {
                throw ApiException.conflito("Assento " + novo + " ja esta ocupado");
            }
            tx.delete(assento(sessao.id(), ingresso.assento()));
            tx.set(assento(sessao.id(), novo), Mapeador.paraMapa(
                    new Assento(novo, Assento.Situacao.VENDIDO, ingresso.clienteId(), null, id)));
            tx.update(ref, "assento", novo);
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
        banco.listar(ingressos().whereEqualTo("sessaoId", sessao.id())
                        .whereEqualTo("status", Ingresso.Status.ATIVO.name()), Ingresso.class)
                .forEach(ingresso -> {
                    estornar(ingresso.id());
                    notificacoes.notificarCliente(ingresso.clienteId(), "Sessao cancelada",
                            "A sessao de " + sessao.filmeTitulo() + " foi cancelada e seu ingresso estornado.");
                });
    }

    /** Libera o assento e devolve os pontos. O uso do cupom nao e devolvido. */
    private void estornar(String id) {
        var ref = ingressos().document(id);
        banco.transacao(tx -> {
            Ingresso ingresso = Banco.exigir(tx.get(ref).get(), Ingresso.class, "Ingresso");
            if (ingresso.status() != Ingresso.Status.ATIVO) {
                throw ApiException.conflito("Ingresso ja utilizado ou cancelado");
            }
            var sessaoRef = banco.colecao("sessoes").document(ingresso.sessaoId());
            var clienteRef = banco.colecao("clientes").document(ingresso.clienteId());
            boolean clienteExiste = tx.get(clienteRef).get().exists();
            tx.update(ref, "status", Ingresso.Status.CANCELADO.name(),
                    "canceladoEm", Mapeador.paraFirestore(Instant.now()));
            tx.delete(assento(ingresso.sessaoId(), ingresso.assento()));
            tx.update(sessaoRef, "assentosVendidos", FieldValue.increment(-1));
            if (clienteExiste) {
                tx.update(clienteRef, "pontos", FieldValue.increment(-Precificacao.pontos(ingresso.valorCentavos())));
            }
            return null;
        });
    }

    /** Check-in na portaria: cada codigo so entra uma vez, dentro da janela da sessao. */
    public Ingresso validar(String codigo) {
        int antecedencia = config.regras().minutosCheckinAntecedencia();
        var encontrados = Banco.aguardar(ingressos().whereEqualTo("codigo", codigo).limit(1).get());
        if (encontrados.isEmpty()) {
            throw ApiException.naoEncontrado("Codigo de ingresso invalido");
        }
        var ref = encontrados.getDocuments().getFirst().getReference();
        banco.transacao(tx -> {
            Ingresso ingresso = Banco.exigir(tx.get(ref).get(), Ingresso.class, "Ingresso");
            Sessao sessao = Banco.exigir(tx.get(banco.colecao("sessoes").document(ingresso.sessaoId())).get(),
                    Sessao.class, "Sessao");
            Instant agora = Instant.now();
            if (ingresso.status() != Ingresso.Status.ATIVO) {
                throw ApiException.conflito("Ingresso " + ingresso.status().name().toLowerCase());
            }
            if (agora.isBefore(sessao.inicio().minus(Duration.ofMinutes(antecedencia)))
                    || agora.isAfter(sessao.fim())) {
                throw ApiException.regra("Entrada liberada de " + antecedencia + " min antes ate o fim da sessao");
            }
            tx.update(ref, "status", Ingresso.Status.UTILIZADO.name(), "utilizadoEm", Mapeador.paraFirestore(agora));
            return null;
        });
        return banco.exigir(ref, Ingresso.class, "Ingresso");
    }

    public void excluir(String id) {
        Ingresso ingresso = banco.exigir(ingressos().document(id), Ingresso.class, "Ingresso");
        if (ingresso.status() != Ingresso.Status.CANCELADO) {
            throw ApiException.conflito("Somente ingressos cancelados podem ser excluidos");
        }
        Banco.aguardar(ingressos().document(id).delete());
    }
}
