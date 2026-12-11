package com.ifgoiano.cinemafirebase.model;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;

public record Cliente(String id, @NotBlank String nome, @NotBlank @Email String email, String telefone)
        implements Documento {
}
