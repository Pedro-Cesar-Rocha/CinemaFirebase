package com.ifgoiano.cinemafirebase.repository;

import com.ifgoiano.cinemafirebase.model.Ingresso;
import com.google.cloud.firestore.Firestore;
import org.springframework.stereotype.Repository;

@Repository
public class IngressoRepository extends FirestoreRepository<Ingresso> {

    public IngressoRepository(Firestore db) {
        super(db, "ingressos", Ingresso.class, "Ingresso");
    }
}
