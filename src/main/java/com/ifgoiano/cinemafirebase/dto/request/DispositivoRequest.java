package com.ifgoiano.cinemafirebase.dto.request;

import jakarta.validation.constraints.NotBlank;

public record DispositivoRequest(@NotBlank String token) {
}
