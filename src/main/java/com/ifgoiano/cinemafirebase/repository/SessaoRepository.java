package com.ifgoiano.cinemafirebase.repository;

import com.ifgoiano.cinemafirebase.model.Sessao;
import com.google.cloud.firestore.Firestore;
import org.springframework.stereotype.Repository;

@Repository
public class SessaoRepository extends FirestoreRepository<Sessao> {

    public SessaoRepository(Firestore db) {
        super(db, "sessoes", Sessao.class, "Sessao");
    }
}
