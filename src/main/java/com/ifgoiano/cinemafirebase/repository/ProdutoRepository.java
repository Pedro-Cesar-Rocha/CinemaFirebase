package com.ifgoiano.cinemafirebase.repository;

import com.google.cloud.firestore.FieldValue;
import com.google.cloud.firestore.Query;
import com.google.cloud.firestore.Transaction;
import com.ifgoiano.cinemafirebase.model.Produto;
import org.springframework.stereotype.Repository;

import java.util.List;

@Repository
public class ProdutoRepository extends FirestoreRepository<Produto> {

    public ProdutoRepository(Banco banco) {
        super(banco, "produtos", Produto.class, "Produto");
    }

    public List<Produto> listar(Produto.Categoria categoria) {
        Query consulta = colecao();
        if (categoria != null) {
            consulta = consulta.whereEqualTo("categoria", categoria.name());
        }
        return listar(consulta.limit(100));
    }

    public void somarEstoque(Transaction tx, String id, long quantidade) {
        tx.update(ref(id), "estoque", FieldValue.increment(quantidade));
    }
}
