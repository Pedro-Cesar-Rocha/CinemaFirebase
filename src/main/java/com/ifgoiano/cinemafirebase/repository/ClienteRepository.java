package com.ifgoiano.cinemafirebase.repository;

import com.google.cloud.firestore.DocumentReference;
import com.google.cloud.firestore.DocumentSnapshot;
import com.google.cloud.firestore.FieldValue;
import com.google.cloud.firestore.SetOptions;
import com.google.cloud.firestore.Transaction;
import com.ifgoiano.cinemafirebase.model.Cliente;
import com.ifgoiano.cinemafirebase.util.Mapeador;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Map;
import java.util.concurrent.ExecutionException;

/** Colecao clientes e o indice de CPFs (cpfs/{cpf}), que garante CPF unico. */
@Repository
public class ClienteRepository extends FirestoreRepository<Cliente> {

    public ClienteRepository(Banco banco) {
        super(banco, "clientes", Cliente.class, "Cliente");
    }

    public List<Cliente> listar(String apos, int limite) {
        return pagina(colecao(), apos, limite);
    }

    /** Mescla com o que ja existir: a Cloud Function de criacao de usuario pode ter gravado o esqueleto antes. */
    public void mesclar(Transaction tx, Cliente cliente) {
        tx.set(ref(cliente.id()), Mapeador.paraMapa(cliente), SetOptions.merge());
    }

    public void somarPontos(Transaction tx, String id, long pontos) {
        tx.update(ref(id), "pontos", FieldValue.increment(pontos));
    }

    @SuppressWarnings("unchecked")
    public List<String> tokens(String uid) {
        DocumentSnapshot doc = Banco.aguardar(ref(uid).get());
        List<String> tokens = doc.exists() ? (List<String>) doc.get("tokensDispositivo") : null;
        return tokens == null ? List.of() : tokens;
    }

    public void adicionarToken(String uid, String token) {
        Banco.aguardar(ref(uid).update("tokensDispositivo", FieldValue.arrayUnion(token)));
    }

    public void removerToken(String uid, String token) {
        Banco.aguardar(ref(uid).update("tokensDispositivo", FieldValue.arrayRemove(token)));
    }

    private DocumentReference cpf(String cpf) {
        return banco.colecao("cpfs").document(cpf);
    }

    public boolean cpfEmUso(Transaction tx, String cpf) throws InterruptedException, ExecutionException {
        return tx.get(cpf(cpf)).get().exists();
    }

    public void reservarCpf(Transaction tx, String cpf, String uid) {
        tx.create(cpf(cpf), Map.of("uid", uid));
    }

    public void liberarCpf(Transaction tx, String cpf) {
        tx.delete(cpf(cpf));
    }

    public void excluirCpf(String cpf) {
        Banco.aguardar(cpf(cpf).delete());
    }
}
