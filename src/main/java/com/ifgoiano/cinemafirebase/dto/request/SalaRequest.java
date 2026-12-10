package com.ifgoiano.cinemafirebase.dto.request;

import com.ifgoiano.cinemafirebase.model.Sala;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;

import java.util.List;

public record SalaRequest(
        @NotBlank String nome,
        @NotNull Sala.Tipo tipo,
        @Min(1) @Max(26) int fileiras,
        @Min(1) @Max(30) int assentosPorFileira,
        List<String> assentosPcd,
        boolean ativa) {
}
