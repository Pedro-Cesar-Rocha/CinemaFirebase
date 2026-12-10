package com.ifgoiano.cinemafirebase.ingresso;

import java.time.Instant;

public record Ingresso(String id, String codigo, String compraId, String sessaoId, String filmeId,
        String filmeTitulo, String salaNome, Instant inicioSessao, String assento, String clienteId, Tipo tipo,
        String documentoMeia, long valorCentavos, String cupom, Status status, Instant criadoEm,
        Instant utilizadoEm, Instant canceladoEm) {

    public enum Tipo {
        INTEIRA, MEIA
    }

    public enum Status {
        ATIVO, UTILIZADO, CANCELADO
    }
}
