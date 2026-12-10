package com.ifgoiano.cinemafirebase.comum;

import com.google.api.core.ApiFuture;
import com.google.cloud.firestore.CollectionReference;
import com.google.cloud.firestore.DocumentReference;
import com.google.cloud.firestore.DocumentSnapshot;
import com.google.cloud.firestore.Firestore;
import com.google.cloud.firestore.Query;
import com.google.cloud.firestore.Transaction;
import com.google.cloud.firestore.WriteBatch;
import org.springframework.stereotype.Component;

import java.util.List;
import java.util.Optional;
import java.util.concurrent.ExecutionException;

/** Acesso ao Firestore. */
@Component
public class Banco {

    private final Firestore db;

    public Banco(Firestore db) {
        this.db = db;
    }

    public Firestore db() {
        return db;
    }

    public CollectionReference colecao(String nome) {
        return db.collection(nome);
    }

    public static <T> T aguardar(ApiFuture<T> futuro) {
        try {
            return futuro.get();
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            throw new IllegalStateException(e);
        } catch (ExecutionException e) {
            for (Throwable causa = e.getCause(); causa != null; causa = causa.getCause()) {
                if (causa instanceof ApiException api) {
                    throw api;
                }
            }
            throw new IllegalStateException(e.getCause());
        }
    }

    public <T> T transacao(Transaction.Function<T> funcao) {
        return aguardar(db.runTransaction(funcao));
    }

    public static <T> Optional<T> ler(DocumentSnapshot doc, Class<T> tipo) {
        return doc.exists() ? Optional.of(Mapeador.deMapa(tipo, doc.getId(), doc.getData())) : Optional.empty();
    }

    public static <T> T exigir(DocumentSnapshot doc, Class<T> tipo, String nome) {
        return ler(doc, tipo).orElseThrow(() -> ApiException.naoEncontrado(nome + " nao encontrado(a)"));
    }

    public <T> T exigir(DocumentReference ref, Class<T> tipo, String nome) {
        return exigir(aguardar(ref.get()), tipo, nome);
    }

    public <T> List<T> listar(Query consulta, Class<T> tipo) {
        return aguardar(consulta.get()).getDocuments().stream()
                .map(d -> Mapeador.deMapa(tipo, d.getId(), d.getData()))
                .toList();
    }

    /** Paginacao por cursor: "apos" e o ID do ultimo documento da pagina anterior. */
    public <T> List<T> pagina(Query consulta, CollectionReference colecao, String apos, int limite, Class<T> tipo) {
        if (apos != null && !apos.isBlank()) {
            DocumentSnapshot cursor = aguardar(colecao.document(apos).get());
            if (!cursor.exists()) {
                throw ApiException.invalido("Cursor de paginacao inexistente");
            }
            consulta = consulta.startAfter(cursor);
        }
        return listar(consulta.limit(Math.clamp(limite, 1, 100)), tipo);
    }

    public void salvar(DocumentReference ref, Record registro) {
        aguardar(ref.set(Mapeador.paraMapa(registro)));
    }

    public void excluirTudo(Query consulta) {
        var documentos = aguardar(consulta.get()).getDocuments();
        for (int i = 0; i < documentos.size(); i += 500) {
            WriteBatch lote = db.batch();
            documentos.subList(i, Math.min(i + 500, documentos.size())).forEach(d -> lote.delete(d.getReference()));
            aguardar(lote.commit());
        }
    }
}
