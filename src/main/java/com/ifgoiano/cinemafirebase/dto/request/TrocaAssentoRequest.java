package com.ifgoiano.cinemafirebase.dto.request;

import jakarta.validation.constraints.NotBlank;

public record TrocaAssentoRequest(@NotBlank String assento) {
}
