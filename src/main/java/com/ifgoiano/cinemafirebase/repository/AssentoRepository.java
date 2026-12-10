package com.ifgoiano.cinemafirebase.repository;

import com.google.cloud.firestore.CollectionReference;
import com.google.cloud.firestore.EventListener;
import com.google.cloud.firestore.ListenerRegistration;
import com.google.cloud.firestore.QuerySnapshot;
import com.google.cloud.firestore.Transaction;
import com.ifgoiano.cinemafirebase.model.Assento;
import com.ifgoiano.cinemafirebase.util.Mapeador;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;
import java.util.concurrent.ExecutionException;

/** Subcolecao sessoes/{id}/assentos. */
@Repository
@RequiredArgsConstructor
public class AssentoRepository {

    private final Banco banco;

    private CollectionReference assentos(String sessaoId) {
        return banco.colecao("sessoes").document(sessaoId).collection("assentos");
    }

    public List<Assento> listar(String sessaoId) {
        return banco.listar(assentos(sessaoId), Assento.class);
    }

    public Optional<Assento> procurar(Transaction tx, String sessaoId, String codigo)
            throws InterruptedException, ExecutionException {
        return Banco.ler(tx.get(assentos(sessaoId).document(codigo)).get(), Assento.class);
    }

    public boolean algumOcupado(Transaction tx, String sessaoId) throws InterruptedException, ExecutionException {
        return !tx.get(assentos(sessaoId).limit(1)).get().isEmpty();
    }

    public void salvar(Transaction tx, String sessaoId, Assento assento) {
        tx.set(assentos(sessaoId).document(assento.id()), Mapeador.paraMapa(assento));
    }

    public void excluir(Transaction tx, String sessaoId, String codigo) {
        tx.delete(assentos(sessaoId).document(codigo));
    }

    public void excluirTodos(String sessaoId) {
        banco.excluirTudo(assentos(sessaoId));
    }

    public void excluirReservas(String sessaoId, String uid) {
        banco.excluirTudo(assentos(sessaoId)
                .whereEqualTo("clienteId", uid)
                .whereEqualTo("status", Assento.Situacao.RESERVADO.name()));
    }

    /** Listener em tempo real: chamado a cada mudanca nos assentos da sessao. */
    public ListenerRegistration ouvir(String sessaoId, EventListener<QuerySnapshot> ouvinte) {
        return assentos(sessaoId).addSnapshotListener(ouvinte);
    }
}
