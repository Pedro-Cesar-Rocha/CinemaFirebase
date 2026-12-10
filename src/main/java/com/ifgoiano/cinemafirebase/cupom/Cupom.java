package com.ifgoiano.cinemafirebase.cupom;

import java.time.Instant;

/** O ID do documento e o proprio codigo do cupom. */
public record Cupom(String id, int percentual, Instant validoAte, long usosMaximos, long usos, boolean ativo) {

    public boolean utilizavel(Instant agora) {
        return ativo && usos < usosMaximos && agora.isBefore(validoAte);
    }
}
