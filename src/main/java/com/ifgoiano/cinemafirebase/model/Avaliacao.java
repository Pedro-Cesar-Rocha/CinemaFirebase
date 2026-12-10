package com.ifgoiano.cinemafirebase.model;

import lombok.Builder;

import java.time.Instant;

/** Fica em filmes/{filmeId}/avaliacoes/{uid}: uma por cliente. */
@Builder
public record Avaliacao(String id, String filmeId, String clienteId, String clienteNome, int nota,
        String comentario, Instant atualizadoEm) implements Documento {
}
