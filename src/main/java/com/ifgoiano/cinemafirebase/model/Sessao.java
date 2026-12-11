package com.ifgoiano.cinemafirebase.model;

import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;

import java.time.Instant;

public record Sessao(String id, @NotBlank String filmeId, @NotBlank String salaId, @NotNull Instant inicio,
        @Min(0) long precoCentavos) implements Documento {
}
