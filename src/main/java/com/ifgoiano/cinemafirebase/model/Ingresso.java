package com.ifgoiano.cinemafirebase.model;

import lombok.Builder;

import java.time.Instant;

@Builder
public record Ingresso(String id, String codigo, String compraId, String sessaoId, String filmeId,
        String filmeTitulo, String salaNome, Instant inicioSessao, String assento, String clienteId, Tipo tipo,
        String documentoMeia, long valorCentavos, String cupom, Status status, Instant criadoEm,
        Instant utilizadoEm, Instant canceladoEm) implements Documento {

    public enum Tipo {
        INTEIRA, MEIA
    }

    public enum Status {
        ATIVO, UTILIZADO, CANCELADO
    }
}
