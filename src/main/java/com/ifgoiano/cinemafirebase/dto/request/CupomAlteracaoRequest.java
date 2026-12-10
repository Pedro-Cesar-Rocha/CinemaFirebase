package com.ifgoiano.cinemafirebase.dto.request;

import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotNull;

import java.time.Instant;

public record CupomAlteracaoRequest(@Min(1) @Max(100) int percentual, @NotNull Instant validoAte,
        @Min(1) long usosMaximos, boolean ativo) {
}
