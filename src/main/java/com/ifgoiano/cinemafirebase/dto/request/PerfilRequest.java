package com.ifgoiano.cinemafirebase.dto.request;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Past;

import java.time.LocalDate;

public record PerfilRequest(@NotBlank String nome, String cpf, @Past LocalDate dataNascimento, String telefone) {
}
