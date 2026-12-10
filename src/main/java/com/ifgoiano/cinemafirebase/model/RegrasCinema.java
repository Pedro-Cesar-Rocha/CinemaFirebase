package com.ifgoiano.cinemafirebase.model;

import lombok.Builder;

/** Parametros de negocio ajustaveis pelo Firebase Remote Config, sem novo deploy. */
@Builder
public record RegrasCinema(
        int maxIngressosPorCompra,
        int minutosReserva,
        int horasLimiteCancelamento,
        int descontoMeiaPercentual,
        int descontoQuartaPercentual,
        int minutosToleranciaVenda,
        int minutosCheckinAntecedencia,
        int minutosLimpezaSala) {

    public static final RegrasCinema PADRAO = new RegrasCinema(6, 10, 2, 50, 50, 15, 60, 20);
}
