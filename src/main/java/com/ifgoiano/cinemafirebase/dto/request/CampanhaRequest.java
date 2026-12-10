package com.ifgoiano.cinemafirebase.dto.request;

import jakarta.validation.constraints.NotBlank;

public record CampanhaRequest(@NotBlank String titulo, @NotBlank String corpo) {
}
