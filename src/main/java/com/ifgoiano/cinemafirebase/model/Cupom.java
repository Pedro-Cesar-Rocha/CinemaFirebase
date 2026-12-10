package com.ifgoiano.cinemafirebase.model;

import lombok.Builder;

import java.time.Instant;

/** O ID do documento e o proprio codigo do cupom. */
@Builder
public record Cupom(String id, int percentual, Instant validoAte, long usosMaximos, long usos, boolean ativo)
        implements Documento {

    public boolean utilizavel(Instant agora) {
        return ativo && usos < usosMaximos && agora.isBefore(validoAte);
    }
}
