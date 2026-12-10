package com.ifgoiano.cinemafirebase.model;

import lombok.Builder;

import java.time.Instant;
import java.time.LocalDate;
import java.util.List;

/** O ID do documento e o UID do Firebase Authentication. */
@Builder
public record Cliente(String id, String nome, String email, String cpf, LocalDate dataNascimento,
        String telefone, Papel papel, long pontos, List<String> tokensDispositivo, Instant criadoEm)
        implements Documento {
}
