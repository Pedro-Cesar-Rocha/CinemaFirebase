package com.ifgoiano.cinemafirebase.sessao;

import java.time.Instant;

/**
 * Documento em sessoes/{id}/assentos/{codigo}. So existe para assentos ocupados.
 * Reservas tem "expiraEm" (politica TTL do Firestore); vendas nao.
 */
public record Assento(String id, Situacao status, String clienteId, Instant expiraEm, String ingressoId) {

    public enum Situacao {
        RESERVADO, VENDIDO
    }

    public boolean disponivelPara(String uid, Instant agora) {
        return status == Situacao.RESERVADO && (clienteId.equals(uid) || !expiraEm.isAfter(agora));
    }

    public boolean ocupado(Instant agora) {
        return status == Situacao.VENDIDO || expiraEm.isAfter(agora);
    }
}
