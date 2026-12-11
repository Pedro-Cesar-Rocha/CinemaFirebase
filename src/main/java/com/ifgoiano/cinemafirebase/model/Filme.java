package com.ifgoiano.cinemafirebase.model;

import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;

public record Filme(String id, @NotBlank String titulo, @NotBlank String sinopse, @NotBlank String diretor,
        @Min(1) int duracaoMin, String posterUrl) implements Documento {
}
