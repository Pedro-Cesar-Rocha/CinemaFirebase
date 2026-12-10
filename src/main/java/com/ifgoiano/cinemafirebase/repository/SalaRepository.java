package com.ifgoiano.cinemafirebase.repository;

import com.google.cloud.firestore.FieldValue;
import com.google.cloud.firestore.Transaction;
import com.ifgoiano.cinemafirebase.model.Sala;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.concurrent.ExecutionException;

@Repository
public class SalaRepository extends FirestoreRepository<Sala> {

    public SalaRepository(Banco banco) {
        super(banco, "salas", Sala.class, "Sala");
    }

    public List<Sala> listarPorNome() {
        return listar(colecao().orderBy("nome"));
    }

    public boolean nomeEmUso(Transaction tx, String nome, String idIgnorado)
            throws InterruptedException, ExecutionException {
        return tx.get(colecao().whereEqualTo("nome", nome)).get().getDocuments().stream()
                .anyMatch(doc -> !doc.getId().equals(idIgnorado));
    }

    public void incrementarAgenda(Transaction tx, String id) {
        tx.update(ref(id), "agendaVersao", FieldValue.increment(1));
    }
}
