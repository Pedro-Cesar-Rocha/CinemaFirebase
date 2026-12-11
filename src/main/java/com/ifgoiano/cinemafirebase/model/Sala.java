package com.ifgoiano.cinemafirebase.model;

import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;

public record Sala(String id, @NotBlank String nome, @Min(1) @Max(26) int fileiras,
        @Min(1) @Max(30) int assentosPorFileira) implements Documento {
}
