package com.ifgoiano.cinemafirebase.dto.request;

import com.ifgoiano.cinemafirebase.model.Ingresso;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;

public record ItemCompraRequest(@NotBlank String assento, @NotNull Ingresso.Tipo tipo, String documentoMeia) {
}
