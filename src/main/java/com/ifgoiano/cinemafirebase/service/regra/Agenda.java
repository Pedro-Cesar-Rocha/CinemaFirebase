package com.ifgoiano.cinemafirebase.service.regra;

import java.time.Instant;
import java.time.ZoneId;

/** Regra de conflito de horario em uma mesma sala. */
public final class Agenda {

    public static final ZoneId FUSO = ZoneId.of("America/Sao_Paulo");

    private Agenda() {
    }

    public static boolean sobrepoe(Instant inicioA, Instant fimA, Instant inicioB, Instant fimB) {
        return inicioA.isBefore(fimB) && inicioB.isBefore(fimA);
    }
}
