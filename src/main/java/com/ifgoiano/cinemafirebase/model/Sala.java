package com.ifgoiano.cinemafirebase.model;

import lombok.Builder;
import lombok.Getter;
import lombok.RequiredArgsConstructor;

import java.util.ArrayList;
import java.util.List;

@Builder
public record Sala(String id, String nome, Tipo tipo, int fileiras, int assentosPorFileira,
        List<String> assentosPcd, boolean ativa, long agendaVersao) implements Documento {

    @Getter
    @RequiredArgsConstructor
    public enum Tipo {
        PADRAO_2D(100), SALA_3D(125), IMAX(150), VIP(180);

        private final int percentualPreco;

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
