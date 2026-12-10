package com.ifgoiano.cinemafirebase.repository;

import com.google.cloud.firestore.FieldValue;
import com.google.cloud.firestore.Transaction;
import com.ifgoiano.cinemafirebase.model.Cupom;
import org.springframework.stereotype.Repository;

import java.util.List;

@Repository
public class CupomRepository extends FirestoreRepository<Cupom> {

    public CupomRepository(Banco banco) {
        super(banco, "cupons", Cupom.class, "Cupom");
    }

    public List<Cupom> listar() {
        return listar(colecao().limit(100));
    }

    public void registrarUso(Transaction tx, String codigo) {
        tx.update(ref(codigo), "usos", FieldValue.increment(1));
    }
}
