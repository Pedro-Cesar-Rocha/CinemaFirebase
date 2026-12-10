package com.ifgoiano.cinemafirebase.service;

import com.ifgoiano.cinemafirebase.dto.request.SessaoRequest;
import com.ifgoiano.cinemafirebase.exception.ApiException;
import com.ifgoiano.cinemafirebase.model.Filme;
import com.ifgoiano.cinemafirebase.model.Sala;
import com.ifgoiano.cinemafirebase.model.Sessao;
import com.ifgoiano.cinemafirebase.repository.AssentoRepository;
import com.ifgoiano.cinemafirebase.repository.Banco;
import com.ifgoiano.cinemafirebase.repository.FilmeRepository;
import com.ifgoiano.cinemafirebase.repository.IngressoRepository;
import com.ifgoiano.cinemafirebase.repository.SalaRepository;
import com.ifgoiano.cinemafirebase.repository.SessaoRepository;
import com.ifgoiano.cinemafirebase.service.regra.Agenda;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

import java.time.Duration;
import java.time.Instant;
import java.time.LocalDate;
import java.util.List;
import java.util.Map;

@Service
@RequiredArgsConstructor
public class SessaoService {

    private final Banco banco;
    private final SessaoRepository sessoes;
    private final SalaRepository salas;
    private final FilmeRepository filmes;
    private final AssentoRepository assentos;
    private final IngressoRepository ingressos;
    private final RemoteConfigService config;
    private final IngressoService ingressoService;

    public List<Sessao> listar(String filmeId, String salaId, LocalDate data) {
        Instant de = data == null ? null : data.atStartOfDay(Agenda.FUSO).toInstant();
        Instant ate = data == null ? null : data.plusDays(1).atStartOfDay(Agenda.FUSO).toInstant();
        return sessoes.listar(filmeId, salaId, de, ate);
    }

    public Sessao buscar(String id) {
        return sessoes.buscar(id);
    }

    public Sessao criar(SessaoRequest dados) {
        return gravar(sessoes.novoId(), dados, true);
    }

    public Sessao atualizar(String id, SessaoRequest dados) {
        return gravar(id, dados, false);
    }

    /**
     * Transacao: valida filme, sala e conflito de horario. Atualizar "agendaVersao" da sala serializa
     * criacoes simultaneas na mesma sala.
     */
    private Sessao gravar(String id, SessaoRequest d, boolean nova) {
        int limpeza = config.regras().minutosLimpezaSala();

        return banco.transacao(tx -> {
            Sala sala = salas.buscar(tx, d.salaId());
            Filme filme = filmes.buscar(tx, d.filmeId());
            Sessao atual = nova ? null : sessoes.buscar(tx, id);

            if (!sala.ativa()) {
                throw ApiException.regra("Sala inativa");
            }
            if (filme.status() == Filme.Status.ENCERRADO) {
                throw ApiException.regra("Filme encerrado nao pode receber sessoes");
            }
            if (d.formato() == Sessao.Formato.F3D && !sala.tipo().suporta3d()) {
                throw ApiException.regra("A sala nao suporta exibicao em 3D");
            }
            if (atual != null) {
                if (atual.status() != Sessao.Status.ABERTA) {
                    throw ApiException.conflito("Somente sessoes abertas podem ser alteradas");
                }
                boolean ocupada = assentos.algumOcupado(tx, id);
                boolean mudouExibicao = !atual.filmeId().equals(d.filmeId()) || !atual.salaId().equals(d.salaId())
                        || !atual.inicio().equals(d.inicio()) || atual.formato() != d.formato();
                if (ocupada && mudouExibicao) {
                    throw ApiException.conflito("Sessao com assentos ocupados: filme, sala, horario e formato sao fixos");
                }
            }

            Instant fim = d.inicio().plus(Duration.ofMinutes(filme.duracaoMin() + (long) limpeza));
            for (Sessao outra : sessoes.daSalaEntre(tx, d.salaId(), d.inicio().minus(Duration.ofHours(12)), fim)) {
                if (!outra.id().equals(id) && outra.status() != Sessao.Status.CANCELADA
                        && Agenda.sobrepoe(d.inicio(), fim, outra.inicio(), outra.fim())) {
                    throw ApiException.conflito("Conflito de horario com a sessao de " + outra.filmeTitulo()
                            + " (" + outra.inicio().atZone(Agenda.FUSO).toLocalTime() + ") nesta sala");
                }
            }

            Sessao sessao = Sessao.builder()
                    .id(id)
                    .filmeId(filme.id())
                    .filmeTitulo(filme.titulo())
                    .salaId(sala.id())
                    .salaNome(sala.nome())
                    .inicio(d.inicio())
                    .fim(fim)
                    .formato(d.formato())
                    .idioma(d.idioma())
                    .precoCentavos(d.precoCentavos())
                    .status(Sessao.Status.ABERTA)
                    .capacidade(sala.capacidade())
                    .assentosVendidos(atual == null ? 0 : atual.assentosVendidos())
                    .build();
            sessoes.salvar(tx, sessao);
            salas.incrementarAgenda(tx, sala.id());
            return sessao;
        });
    }

    /** Bloqueia novas vendas e estorna todos os ingressos ativos. */
    public Sessao cancelar(String id) {
        Sessao sessao = buscar(id);
        if (sessao.status() == Sessao.Status.ENCERRADA) {
            throw ApiException.conflito("Sessao ja encerrada");
        }
        sessoes.atualizar(id, Map.of("status", Sessao.Status.CANCELADA.name()));
        ingressoService.estornarSessao(sessao);
        assentos.excluirTodos(id);
        return buscar(id);
    }

    public void excluir(String id) {
        banco.transacao(tx -> {
            sessoes.buscar(tx, id);
            if (ingressos.existeDaSessao(tx, id)) {
                throw ApiException.conflito("Sessao com ingressos emitidos nao pode ser excluida; cancele-a");
            }
            sessoes.excluir(tx, id);
            return null;
        });
        assentos.excluirTodos(id);
    }
}
