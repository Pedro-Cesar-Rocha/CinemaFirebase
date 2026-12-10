package com.ifgoiano.cinemafirebase.repository;

import com.google.cloud.firestore.Query;
import com.ifgoiano.cinemafirebase.model.Filme;
import org.springframework.stereotype.Repository;

import java.util.List;

@Repository
public class FilmeRepository extends FirestoreRepository<Filme> {

    public FilmeRepository(Banco banco) {
        super(banco, "filmes", Filme.class, "Filme");
    }

    public List<Filme> listar(Filme.Status status, String genero, String apos, int limite) {
        Query consulta = colecao();
        if (status != null) {
            consulta = consulta.whereEqualTo("status", status.name());
        }
        if (genero != null) {
            consulta = consulta.whereArrayContains("generos", genero);
        }
        return pagina(consulta, apos, limite);
    }
}
