package com.ifgoiano.cinemafirebase.repository;

import com.ifgoiano.cinemafirebase.model.Cliente;
import com.google.cloud.firestore.Firestore;
import org.springframework.stereotype.Repository;

@Repository
public class ClienteRepository extends FirestoreRepository<Cliente> {

    public ClienteRepository(Firestore db) {
        super(db, "clientes", Cliente.class, "Cliente");
    }
}
