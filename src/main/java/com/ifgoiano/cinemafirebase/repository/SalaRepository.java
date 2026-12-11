package com.ifgoiano.cinemafirebase.repository;

import com.ifgoiano.cinemafirebase.model.Sala;
import com.google.cloud.firestore.Firestore;
import org.springframework.stereotype.Repository;

@Repository
public class SalaRepository extends FirestoreRepository<Sala> {

    public SalaRepository(Firestore db) {
        super(db, "salas", Sala.class, "Sala");
    }
}
