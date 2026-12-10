package com.ifgoiano.cinemafirebase.dto.request;

import com.ifgoiano.cinemafirebase.model.Papel;
import jakarta.validation.constraints.NotNull;

public record PapelRequest(@NotNull Papel papel) {
}
