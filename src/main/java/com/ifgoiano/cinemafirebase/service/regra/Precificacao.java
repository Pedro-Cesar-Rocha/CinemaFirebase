package com.ifgoiano.cinemafirebase.service.regra;

import com.ifgoiano.cinemafirebase.model.Ingresso;

import java.time.DayOfWeek;

/**
 * Preco = base x tipo de sala; depois o MAIOR desconto entre meia-entrada e quarta-feira
 * (nao acumulam); por fim o cupom. Valores sempre em centavos.
 */
public final class Precificacao {

    private Precificacao() {
    }

    public static long calcular(long baseCentavos, int percentualSala, Ingresso.Tipo tipo, DayOfWeek dia,
            int descontoMeia, int descontoQuarta, int percentualCupom) {
        long valor = baseCentavos * percentualSala / 100;
        int meia = tipo == Ingresso.Tipo.MEIA ? descontoMeia : 0;
        int quarta = dia == DayOfWeek.WEDNESDAY ? descontoQuarta : 0;
        valor = aplicar(valor, Math.max(meia, quarta));
        return aplicar(valor, percentualCupom);
    }

    private static long aplicar(long valor, int desconto) {
        return valor * (100 - Math.clamp(desconto, 0, 100)) / 100;
    }

    /** 1 ponto de fidelidade por real gasto. */
    public static long pontos(long valorCentavos) {
        return valorCentavos / 100;
    }
}
