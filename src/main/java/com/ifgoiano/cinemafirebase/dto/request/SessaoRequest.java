package com.ifgoiano.cinemafirebase.dto.request;

import com.ifgoiano.cinemafirebase.model.Sessao;
import jakarta.validation.constraints.Future;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;

import java.time.Instant;

public record SessaoRequest(
        @NotBlank String filmeId,
        @NotBlank String salaId,
        @NotNull @Future Instant inicio,
        @NotNull Sessao.Formato formato,
        @NotNull Sessao.Idioma idioma,
        @Min(100) long precoCentavos) {
}
