package com.ifgoiano.cinemafirebase.dto.request;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Past;
import jakarta.validation.constraints.Size;

import java.time.LocalDate;

public record RegistroRequest(
        @NotBlank String nome,
        @NotBlank @Email String email,
        @NotBlank @Size(min = 8, message = "a senha precisa de ao menos 8 caracteres") String senha,
        @NotBlank String cpf,
        @NotNull @Past LocalDate dataNascimento,
        String telefone) {
}
