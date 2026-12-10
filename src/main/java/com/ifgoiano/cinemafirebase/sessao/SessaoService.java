package com.ifgoiano.cinemafirebase.sessao;

import com.google.cloud.firestore.CollectionReference;
import com.google.cloud.firestore.FieldValue;
import com.google.cloud.firestore.Query;
import com.ifgoiano.cinemafirebase.comum.ApiException;
import com.ifgoiano.cinemafirebase.comum.Banco;
import com.ifgoiano.cinemafirebase.comum.Mapeador;
import com.ifgoiano.cinemafirebase.config.RemoteConfigService;
import com.ifgoiano.cinemafirebase.filme.Filme;
import com.ifgoiano.cinemafirebase.ingresso.IngressoService;
import com.ifgoiano.cinemafirebase.sala.Sala;
import org.springframework.stereotype.Service;

import java.time.Duration;
import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneId;
import java.util.List;

@Service
public class SessaoService {

    public static final ZoneId FUSO = ZoneId.of("America/Sao_Paulo");

    private final Banco banco;
    private final RemoteConfigService config;
    private final IngressoService ingressos;

    public SessaoService(Banco banco, RemoteConfigService config, IngressoService ingressos) {
        this.banco = banco;
        this.config = config;
        this.ingressos = ingressos;
    }

    private CollectionReference sessoes() {
        return banco.colecao("sessoes");
    }

    public List<Sessao> listar(String filmeId, String salaId, LocalDate data) {
        Query consulta = sessoes();
        if (filmeId != null) {
            consulta = consulta.whereEqualTo("filmeId", filmeId);
        } else if (salaId != null) {
            consulta = consulta.whereEqualTo("salaId", salaId);
        }
        if (data != null) {
            consulta = consulta
                    .whereGreaterThanOrEqualTo("inicio", Mapeador.paraFirestore(data.atStartOfDay(FUSO).toInstant()))
                    .whereLessThan("inicio", Mapeador.paraFirestore(data.plusDays(1).atStartOfDay(FUSO).toInstant()));
        }
        return banco.listar(consulta.orderBy("inicio").limit(200), Sessao.class).stream()
                .filter(s -> salaId == null || s.salaId().equals(salaId))
                .toList();
    }

    public Sessao buscar(String id) {
        return banco.exigir(sessoes().document(id), Sessao.class, "Sessao");
    }

    public Sessao criar(SessaoController.Dados dados) {
        return gravar(sessoes().document().getId(), dados, true);
    }

    public Sessao atualizar(String id, SessaoController.Dados dados) {
        return gravar(id, dados, false);
    }

    /**
     * Transacao: valida filme, sala e conflito de horario. Atualizar "agendaVersao" da sala serializa
     * criacoes simultaneas na mesma sala.
     */
    private Sessao gravar(String id, SessaoController.Dados d, boolean nova) {
        int limpeza = config.regras().minutosLimpezaSala();
        var ref = sessoes().document(id);
        var salaRef = banco.colecao("salas").document(d.salaId());
        var filmeRef = banco.colecao("filmes").document(d.filmeId());

        return banco.transacao(tx -> {
            Sala sala = Banco.exigir(tx.get(salaRef).get(), Sala.class, "Sala");
            Filme filme = Banco.exigir(tx.get(filmeRef).get(), Filme.class, "Filme");
            Sessao atual = nova ? null : Banco.exigir(tx.get(ref).get(), Sessao.class, "Sessao");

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
                boolean ocupada = !tx.get(ref.collection("assentos").limit(1)).get().isEmpty();
                boolean mudouExibicao = !atual.filmeId().equals(d.filmeId()) || !atual.salaId().equals(d.salaId())
                        || !atual.inicio().equals(d.inicio()) || atual.formato() != d.formato();
                if (ocupada && mudouExibicao) {
                    throw ApiException.conflito("Sessao com assentos ocupados: filme, sala, horario e formato sao fixos");
                }
            }

            Instant fim = d.inicio().plus(Duration.ofMinutes(filme.duracaoMin() + (long) limpeza));
            Query vizinhas = sessoes()
                    .whereEqualTo("salaId", d.salaId())
                    .whereGreaterThanOrEqualTo("inicio", Mapeador.paraFirestore(d.inicio().minus(Duration.ofHours(12))))
                    .whereLessThan("inicio", Mapeador.paraFirestore(fim));
            for (var doc : tx.get(vizinhas).get().getDocuments()) {
                Sessao outra = Mapeador.deMapa(Sessao.class, doc.getId(), doc.getData());
                if (!outra.id().equals(id) && outra.status() != Sessao.Status.CANCELADA
                        && Agenda.sobrepoe(d.inicio(), fim, outra.inicio(), outra.fim())) {
                    throw ApiException.conflito("Conflito de horario com a sessao de " + outra.filmeTitulo()
                            + " (" + outra.inicio().atZone(FUSO).toLocalTime() + ") nesta sala");
                }
            }

            Sessao sessao = new Sessao(id, filme.id(), filme.titulo(), sala.id(), sala.nome(), d.inicio(), fim,
                    d.formato(), d.idioma(), d.precoCentavos(), Sessao.Status.ABERTA, sala.capacidade(),
                    atual == null ? 0 : atual.assentosVendidos());
            tx.set(ref, Mapeador.paraMapa(sessao));
            tx.update(salaRef, "agendaVersao", FieldValue.increment(1));
            return sessao;
        });
    }

    /** Bloqueia novas vendas e estorna todos os ingressos ativos. */
    public Sessao cancelar(String id) {
        Sessao sessao = buscar(id);
        if (sessao.status() == Sessao.Status.ENCERRADA) {
            throw ApiException.conflito("Sessao ja encerrada");
        }
        var ref = sessoes().document(id);
        Banco.aguardar(ref.update("status", Sessao.Status.CANCELADA.name()));
        ingressos.estornarSessao(sessao);
        banco.excluirTudo(ref.collection("assentos"));
        return buscar(id);
    }

    public void excluir(String id) {
        var ref = sessoes().document(id);
        banco.transacao(tx -> {
            Banco.exigir(tx.get(ref).get(), Sessao.class, "Sessao");
            if (!tx.get(banco.colecao("ingressos").whereEqualTo("sessaoId", id).limit(1)).get().isEmpty()) {
                throw ApiException.conflito("Sessao com ingressos emitidos nao pode ser excluida; cancele-a");
            }
            tx.delete(ref);
            return null;
        });
        banco.excluirTudo(ref.collection("assentos"));
    }
}
