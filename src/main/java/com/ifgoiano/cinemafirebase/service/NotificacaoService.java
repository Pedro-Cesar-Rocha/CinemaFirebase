package com.ifgoiano.cinemafirebase.service;

import com.google.firebase.messaging.FirebaseMessaging;
import com.google.firebase.messaging.FirebaseMessagingException;
import com.google.firebase.messaging.Message;
import com.google.firebase.messaging.MessagingErrorCode;
import com.google.firebase.messaging.MulticastMessage;
import com.google.firebase.messaging.Notification;
import com.ifgoiano.cinemafirebase.exception.ApiException;
import com.ifgoiano.cinemafirebase.model.Notificacao;
import com.ifgoiano.cinemafirebase.repository.ClienteRepository;
import com.ifgoiano.cinemafirebase.repository.NotificacaoRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

import java.util.List;

/** Push pelo Firebase Cloud Messaging, com historico em clientes/{uid}/notificacoes. */
@Slf4j
@Service
@RequiredArgsConstructor
public class NotificacaoService {

    public static final String TOPICO_ESTREIAS = "estreias";

    private final NotificacaoRepository notificacoes;
    private final ClienteRepository clientes;
    private final FirebaseMessaging messaging;

    public List<Notificacao> listar(String uid) {
        return notificacoes.recentes(uid);
    }

    public void marcarLida(String uid, String id) {
        notificacoes.buscar(uid, id);
        notificacoes.marcarLida(uid, id);
    }

    public void excluir(String uid, String id) {
        notificacoes.buscar(uid, id);
        notificacoes.excluir(uid, id);
    }

    /** Nunca interrompe a operacao de negocio que a originou. */
    public void notificarCliente(String uid, String titulo, String corpo) {
        try {
            notificacoes.adicionar(uid, titulo, corpo);
            List<String> tokens = clientes.tokens(uid);
            if (tokens.isEmpty()) {
                return;
            }
            var envio = messaging.sendEachForMulticast(MulticastMessage.builder()
                    .addAllTokens(tokens)
                    .setNotification(Notification.builder().setTitle(titulo).setBody(corpo).build())
                    .build());
            for (int i = 0; i < envio.getResponses().size(); i++) {
                var erro = envio.getResponses().get(i).getException();
                if (erro != null && erro.getMessagingErrorCode() == MessagingErrorCode.UNREGISTERED) {
                    clientes.removerToken(uid, tokens.get(i));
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
        clientes.adicionarToken(uid, token);
    }

    public void removerDispositivo(String uid, String token) throws FirebaseMessagingException {
        messaging.unsubscribeFromTopic(List.of(token), TOPICO_ESTREIAS);
        clientes.removerToken(uid, token);
    }

    public String campanha(String titulo, String corpo) throws FirebaseMessagingException {
        return messaging.send(Message.builder()
                .setTopic(TOPICO_ESTREIAS)
                .setNotification(Notification.builder().setTitle(titulo).setBody(corpo).build())
                .build());
    }
}
