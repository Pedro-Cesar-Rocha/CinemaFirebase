package com.ifgoiano.cinemafirebase.sessao;

import java.time.Instant;

/** Regra de conflito de horario em uma mesma sala. */
public final class Agenda {

    private Agenda() {
    }

    public static boolean sobrepoe(Instant inicioA, Instant fimA, Instant inicioB, Instant fimB) {
        return inicioA.isBefore(fimB) && inicioB.isBefore(fimA);
    }
}
