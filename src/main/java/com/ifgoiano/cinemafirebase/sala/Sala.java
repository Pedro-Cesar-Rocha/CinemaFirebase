package com.ifgoiano.cinemafirebase.sala;

import java.util.ArrayList;
import java.util.List;

public record Sala(String id, String nome, Tipo tipo, int fileiras, int assentosPorFileira,
        List<String> assentosPcd, boolean ativa, long agendaVersao) {

    public enum Tipo {
        PADRAO_2D(100), SALA_3D(125), IMAX(150), VIP(180);

        private final int percentualPreco;

        Tipo(int percentualPreco) {
            this.percentualPreco = percentualPreco;
        }

        public int percentualPreco() {
            return percentualPreco;
        }

        public boolean suporta3d() {
            return this == SALA_3D || this == IMAX;
        }
    }

    public int capacidade() {
        return fileiras * assentosPorFileira;
    }

    /** Codigos no formato A1..Z30. */
    public List<String> assentos() {
        List<String> codigos = new ArrayList<>(capacidade());
        for (int f = 0; f < fileiras; f++) {
            for (int n = 1; n <= assentosPorFileira; n++) {
                codigos.add("" + (char) ('A' + f) + n);
            }
        }
        return codigos;
    }
}
