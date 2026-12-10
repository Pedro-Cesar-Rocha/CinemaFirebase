package com.ifgoiano.cinemafirebase.dto.request;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotEmpty;

import java.util.List;

public record ReservaRequest(@NotEmpty List<@NotBlank String> assentos) {
}
