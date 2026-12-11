package com.ifgoiano.cinemafirebase.model;

import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;

import java.util.ArrayList;
import java.util.List;

public record Sala(String id, @NotBlank String nome, @Min(1) @Max(26) int fileiras,
        @Min(1) @Max(30) int assentosPorFileira) implements Documento {

    /** Codigos dos assentos: A1, A2, ... (uma letra por fileira). */
    public List<String> assentos() {
        List<String> codigos = new ArrayList<>();
        for (int f = 0; f < fileiras; f++) {
            for (int n = 1; n <= assentosPorFileira; n++) {
                codigos.add("" + (char) ('A' + f) + n);
            }
        }
        return codigos;
    }
}
