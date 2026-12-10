package com.ifgoiano.cinemafirebase.dto.request;

import com.ifgoiano.cinemafirebase.model.Classificacao;
import com.ifgoiano.cinemafirebase.model.Filme;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

import java.util.List;

public record FilmeRequest(
        @NotBlank @Size(max = 150) String titulo,
        @NotBlank @Size(max = 2000) String sinopse,
        @NotBlank String diretor,
        @Min(1) @Max(400) int duracaoMin,
        @NotNull Classificacao classificacao,
        @NotEmpty List<@NotBlank String> generos,
        @NotNull Filme.Status status) {
}
