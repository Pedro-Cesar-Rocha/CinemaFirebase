package com.ifgoiano.cinemafirebase.repository;

import com.google.cloud.firestore.CollectionReference;
import com.google.cloud.firestore.FieldValue;
import com.google.cloud.firestore.Query;
import com.ifgoiano.cinemafirebase.model.Notificacao;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Map;

/** Subcolecao clientes/{uid}/notificacoes. */
@Repository
@RequiredArgsConstructor
public class NotificacaoRepository {

    private final Banco banco;

    private CollectionReference notificacoes(String uid) {
        return banco.colecao("clientes").document(uid).collection("notificacoes");
    }

    public List<Notificacao> recentes(String uid) {
        return banco.listar(notificacoes(uid).orderBy("criadoEm", Query.Direction.DESCENDING).limit(50),
                Notificacao.class);
    }

    public Notificacao buscar(String uid, String id) {
        return Banco.exigir(Banco.aguardar(notificacoes(uid).document(id).get()), Notificacao.class, "Notificacao");
    }

    public void adicionar(String uid, String titulo, String corpo) {
        Banco.aguardar(notificacoes(uid).add(Map.of(
                "titulo", titulo, "corpo", corpo, "lida", false, "criadoEm", FieldValue.serverTimestamp())));
    }

    public void marcarLida(String uid, String id) {
        Banco.aguardar(notificacoes(uid).document(id).update("lida", true));
    }

    public void excluir(String uid, String id) {
        Banco.aguardar(notificacoes(uid).document(id).delete());
    }

    public void excluirTodas(String uid) {
        banco.excluirTudo(notificacoes(uid));
    }
}
