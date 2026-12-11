package com.ifgoiano.cinemafirebase.repository;

import com.ifgoiano.cinemafirebase.exception.ApiException;
import com.ifgoiano.cinemafirebase.model.Documento;
import com.ifgoiano.cinemafirebase.util.Mapeador;
import com.google.api.core.ApiFuture;
import com.google.cloud.firestore.CollectionReference;
import com.google.cloud.firestore.DocumentSnapshot;
import com.google.cloud.firestore.Firestore;
import com.google.cloud.firestore.Query;

import java.util.List;
import java.util.concurrent.ExecutionException;

/** CRUD basico de uma colecao do Firestore. */
public abstract class FirestoreRepository<T extends Record & Documento> {

    protected final CollectionReference colecao;
    private final Class<T> tipo;
    private final String rotulo;

    protected FirestoreRepository(Firestore db, String nomeColecao, Class<T> tipo, String rotulo) {
        this.colecao = db.collection(nomeColecao);
        this.tipo = tipo;
        this.rotulo = rotulo;
    }

    public String novoId() {
        return colecao.document().getId();
    }

    public List<T> listar() {
        return consultar(colecao);
    }

    public List<T> listarPor(String campo, String valor) {
        return consultar(colecao.whereEqualTo(campo, valor));
    }

    public boolean existe(String id) {
        return aguardar(colecao.document(id).get()).exists();
    }

    public T buscar(String id) {
        DocumentSnapshot doc = aguardar(colecao.document(id).get());
        if (!doc.exists()) {
            throw ApiException.naoEncontrado(rotulo + " nao encontrado(a)");
        }
        return Mapeador.deMapa(tipo, doc.getId(), doc.getData());
    }

    /** Cria o documento ou substitui o que existe com o mesmo ID. */
    public T salvar(T documento) {
        aguardar(colecao.document(documento.id()).set(Mapeador.paraMapa(documento)));
        return documento;
    }

    public void excluir(String id) {
        aguardar(colecao.document(id).delete());
    }

    private List<T> consultar(Query consulta) {
        return aguardar(consulta.get()).getDocuments().stream()
                .map(d -> Mapeador.deMapa(tipo, d.getId(), d.getData()))
                .toList();
    }

    protected static <R> R aguardar(ApiFuture<R> futuro) {
        try {
            return futuro.get();
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            throw new IllegalStateException(e);
        } catch (ExecutionException e) {
            // Erros lancados dentro de uma transacao chegam embrulhados
            for (Throwable causa = e.getCause(); causa != null; causa = causa.getCause()) {
                if (causa instanceof ApiException api) {
                    throw api;
                }
            }
            throw new IllegalStateException(e.getCause());
        }
    }
}
