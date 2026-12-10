package com.ifgoiano.cinemafirebase.model;

import lombok.Builder;

import java.time.Instant;
import java.util.List;

@Builder
public record Filme(String id, String titulo, String sinopse, String diretor, int duracaoMin,
        Classificacao classificacao, List<String> generos, Status status, String posterUrl,
        double mediaAvaliacao, long totalAvaliacoes, Instant criadoEm) implements Documento {

    public enum Status {
        EM_BREVE, EM_CARTAZ, ENCERRADO
    }
}
