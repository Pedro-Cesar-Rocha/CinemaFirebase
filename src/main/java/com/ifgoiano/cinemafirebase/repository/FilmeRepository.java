package com.ifgoiano.cinemafirebase.repository;

import com.ifgoiano.cinemafirebase.model.Filme;
import com.google.cloud.firestore.Firestore;
import org.springframework.stereotype.Repository;

@Repository
public class FilmeRepository extends FirestoreRepository<Filme> {

    public FilmeRepository(Firestore db) {
        super(db, "filmes", Filme.class, "Filme");
    }
}
