package com.ifgoiano.cinemafirebase.dto.request;

import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.Size;

public record AvaliacaoRequest(@Min(1) @Max(5) int nota, @Size(max = 500) String comentario) {
}
