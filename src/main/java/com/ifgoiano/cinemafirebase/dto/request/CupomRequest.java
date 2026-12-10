package com.ifgoiano.cinemafirebase.dto.request;

import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;

import java.time.Instant;

public record CupomRequest(@NotNull @Pattern(regexp = "[A-Za-z0-9]{3,20}") String codigo,
        @Min(1) @Max(100) int percentual, @NotNull Instant validoAte, @Min(1) long usosMaximos) {
}
