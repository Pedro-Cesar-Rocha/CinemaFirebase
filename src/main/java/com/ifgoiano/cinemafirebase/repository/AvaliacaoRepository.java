package com.ifgoiano.cinemafirebase.repository;

import com.google.cloud.firestore.CollectionReference;
import com.ifgoiano.cinemafirebase.model.Avaliacao;
import com.ifgoiano.cinemafirebase.util.Mapeador;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Repository;

import java.util.List;

/** Subcolecao filmes/{filmeId}/avaliacoes/{uid}. */
@Repository
@RequiredArgsConstructor
public class AvaliacaoRepository {

    private final Banco banco;

    private CollectionReference avaliacoes(String filmeId) {
        return banco.colecao("filmes").document(filmeId).collection("avaliacoes");
    }

    public List<Avaliacao> doFilme(String filmeId) {
        return banco.listar(avaliacoes(filmeId).limit(100), Avaliacao.class);
    }

    /** Consulta de grupo de colecoes: as avaliacoes do cliente em qualquer filme. */
    public List<Avaliacao> doCliente(String uid) {
        return banco.listar(banco.grupo("avaliacoes").whereEqualTo("clienteId", uid), Avaliacao.class);
    }

    public Avaliacao buscar(String filmeId, String uid) {
        return Banco.exigir(Banco.aguardar(avaliacoes(filmeId).document(uid).get()), Avaliacao.class, "Avaliacao");
    }

    public void salvar(Avaliacao avaliacao) {
        Banco.aguardar(avaliacoes(avaliacao.filmeId()).document(avaliacao.id()).set(Mapeador.paraMapa(avaliacao)));
    }

    public void excluir(String filmeId, String uid) {
        Banco.aguardar(avaliacoes(filmeId).document(uid).delete());
    }

    public void excluirDoFilme(String filmeId) {
        banco.excluirTudo(avaliacoes(filmeId));
    }
}
