package com.ifgoiano.cinemafirebase.repository;

import com.google.cloud.firestore.CollectionReference;
import com.google.cloud.firestore.DocumentReference;
import com.google.cloud.firestore.Query;
import com.google.cloud.firestore.Transaction;
import com.ifgoiano.cinemafirebase.model.Documento;
import com.ifgoiano.cinemafirebase.util.Mapeador;
import lombok.AccessLevel;
import lombok.RequiredArgsConstructor;

import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.concurrent.ExecutionException;

/** Operacoes comuns de uma colecao; cada repositorio acrescenta apenas as suas consultas. */
@RequiredArgsConstructor(access = AccessLevel.PROTECTED)
public abstract class FirestoreRepository<T extends Record & Documento> {

    protected final Banco banco;
    private final String nomeColecao;
    private final Class<T> tipo;
    private final String rotulo;

    public CollectionReference colecao() {
        return banco.colecao(nomeColecao);
    }

    public DocumentReference ref(String id) {
        return colecao().document(id);
    }

    public String novoId() {
        return colecao().document().getId();
    }

    public T buscar(String id) {
        return Banco.exigir(Banco.aguardar(ref(id).get()), tipo, rotulo);
    }

    public T buscar(Transaction tx, String id) throws InterruptedException, ExecutionException {
        return Banco.exigir(tx.get(ref(id)).get(), tipo, rotulo);
    }

    public Optional<T> procurar(Transaction tx, String id) throws InterruptedException, ExecutionException {
        return Banco.ler(tx.get(ref(id)).get(), tipo);
    }

    public boolean existe(Transaction tx, String id) throws InterruptedException, ExecutionException {
        return tx.get(ref(id)).get().exists();
    }

    protected List<T> listar(Query consulta) {
        return banco.listar(consulta, tipo);
    }

    protected List<T> pagina(Query consulta, String apos, int limite) {
        return banco.pagina(consulta, colecao(), apos, limite, tipo);
    }

    public void salvar(T documento) {
        Banco.aguardar(ref(documento.id()).set(Mapeador.paraMapa(documento)));
    }

    public void salvar(Transaction tx, T documento) {
        tx.set(ref(documento.id()), Mapeador.paraMapa(documento));
    }

    public void criar(Transaction tx, T documento) {
        tx.create(ref(documento.id()), Mapeador.paraMapa(documento));
    }

    public void atualizar(String id, Map<String, Object> campos) {
        Banco.aguardar(ref(id).update(campos));
    }

    public void atualizar(Transaction tx, String id, Map<String, Object> campos) {
        tx.update(ref(id), campos);
    }

    public void excluir(String id) {
        Banco.aguardar(ref(id).delete());
    }

    public void excluir(Transaction tx, String id) {
        tx.delete(ref(id));
    }
}
