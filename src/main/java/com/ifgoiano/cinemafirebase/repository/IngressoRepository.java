package com.ifgoiano.cinemafirebase.repository;

import com.ifgoiano.cinemafirebase.exception.ApiException;
import com.ifgoiano.cinemafirebase.model.Ingresso;
import com.ifgoiano.cinemafirebase.util.Mapeador;
import com.google.cloud.firestore.DocumentReference;
import com.google.cloud.firestore.FieldValue;
import com.google.cloud.firestore.Firestore;
import org.springframework.stereotype.Repository;

@Repository
public class IngressoRepository extends FirestoreRepository<Ingresso> {

    private final Firestore db;

    public IngressoRepository(Firestore db) {
        super(db, "ingressos", Ingresso.class, "Ingresso");
        this.db = db;
    }

    /** Transacao: o mesmo assento nao e vendido duas vezes, nem em compras simultaneas. */
    public Ingresso salvarSeLivre(Ingresso ingresso) {
        DocumentReference sessao = db.collection("sessoes").document(ingresso.sessaoId());
        return aguardar(db.runTransaction(tx -> {
            tx.get(sessao).get();
            boolean ocupado = tx.get(colecao.whereEqualTo("sessaoId", ingresso.sessaoId())
                            .whereEqualTo("assento", ingresso.assento())).get().getDocuments().stream()
                    .anyMatch(d -> !d.getId().equals(ingresso.id()));
            if (ocupado) {
                throw ApiException.conflito("Assento " + ingresso.assento() + " ja vendido nesta sessao");
            }
            tx.set(colecao.document(ingresso.id()), Mapeador.paraMapa(ingresso));
            // Escrever na sessao faz as vendas simultaneas dela entrarem em fila
            tx.update(sessao, "ultimaVenda", FieldValue.serverTimestamp());
            return ingresso;
        }));
    }
}
