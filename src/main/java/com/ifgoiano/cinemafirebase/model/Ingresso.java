package com.ifgoiano.cinemafirebase.model;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;

public record Ingresso(String id, @NotBlank String sessaoId, @NotBlank String clienteId,
        @NotBlank @Pattern(regexp = "[A-Z][0-9]{1,2}", message = "use o formato A1") String assento)
        implements Documento {
}
