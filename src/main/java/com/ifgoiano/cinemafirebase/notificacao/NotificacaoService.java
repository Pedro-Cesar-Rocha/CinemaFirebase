package com.ifgoiano.cinemafirebase.notificacao;

import com.google.cloud.firestore.FieldValue;
import com.google.firebase.messaging.FirebaseMessaging;
import com.google.firebase.messaging.FirebaseMessagingException;
import com.google.firebase.messaging.Message;
import com.google.firebase.messaging.MessagingErrorCode;
import com.google.firebase.messaging.MulticastMessage;
import com.google.firebase.messaging.Notification;
import com.ifgoiano.cinemafirebase.comum.ApiException;
import com.ifgoiano.cinemafirebase.comum.Banco;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;

import java.util.List;
import java.util.Map;

/** Push pelo Firebase Cloud Messaging, com historico em clientes/{uid}/notificacoes. */
@Service
public class NotificacaoService {

    public static final String TOPICO_ESTREIAS = "estreias";
    private static final Logger log = LoggerFactory.getLogger(NotificacaoService.class);

    private final Banco banco;
    private final FirebaseMessaging messaging;

    public NotificacaoService(Banco banco, FirebaseMessaging messaging) {
        this.banco = banco;
        this.messaging = messaging;
    }

    /** Nunca interrompe a operacao de negocio que a originou. */
    @SuppressWarnings("unchecked")
    public void notificarCliente(String uid, String titulo, String corpo) {
        try {
            var cliente = banco.colecao("clientes").document(uid);
            Banco.aguardar(cliente.collection("notificacoes").add(Map.of(
                    "titulo", titulo, "corpo", corpo, "lida", false, "criadoEm", FieldValue.serverTimestamp())));
            var doc = Banco.aguardar(cliente.get());
            List<String> tokens = doc.exists() ? (List<String>) doc.get("tokensDispositivo") : null;
            if (tokens == null || tokens.isEmpty()) {
                return;
            }
            var envio = messaging.sendEachForMulticast(MulticastMessage.builder()
                    .addAllTokens(tokens)
                    .setNotification(Notification.builder().setTitle(titulo).setBody(corpo).build())
                    .build());
            for (int i = 0; i < envio.getResponses().size(); i++) {
                var erro = envio.getResponses().get(i).getException();
                if (erro != null && erro.getMessagingErrorCode() == MessagingErrorCode.UNREGISTERED) {
                    Banco.aguardar(cliente.update("tokensDispositivo", FieldValue.arrayRemove(tokens.get(i))));
                }
            }
        } catch (Exception e) {
            log.warn("Nao foi possivel notificar o cliente: {}", e.getMessage());
        }
    }

    public void registrarDispositivo(String uid, String token) throws FirebaseMessagingException {
        var resposta = messaging.subscribeToTopic(List.of(token), TOPICO_ESTREIAS);
        if (resposta.getFailureCount() > 0) {
            throw ApiException.invalido("Token de dispositivo invalido");
        }
        Banco.aguardar(banco.colecao("clientes").document(uid)
                .update("tokensDispositivo", FieldValue.arrayUnion(token)));
    }

    public void removerDispositivo(String uid, String token) throws FirebaseMessagingException {
        messaging.unsubscribeFromTopic(List.of(token), TOPICO_ESTREIAS);
        Banco.aguardar(banco.colecao("clientes").document(uid)
                .update("tokensDispositivo", FieldValue.arrayRemove(token)));
    }

    public String campanha(String titulo, String corpo) throws FirebaseMessagingException {
        return messaging.send(Message.builder()
                .setTopic(TOPICO_ESTREIAS)
                .setNotification(Notification.builder().setTitle(titulo).setBody(corpo).build())
                .build());
    }
}
