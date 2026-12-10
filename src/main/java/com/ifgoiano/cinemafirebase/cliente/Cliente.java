package com.ifgoiano.cinemafirebase.cliente;

import com.ifgoiano.cinemafirebase.seguranca.Papel;

import java.time.Instant;
import java.time.LocalDate;
import java.util.List;

/** O ID do documento e o UID do Firebase Authentication. */
public record Cliente(String id, String nome, String email, String cpf, LocalDate dataNascimento,
        String telefone, Papel papel, long pontos, List<String> tokensDispositivo, Instant criadoEm) {
}
