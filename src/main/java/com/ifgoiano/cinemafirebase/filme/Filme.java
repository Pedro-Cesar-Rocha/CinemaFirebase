package com.ifgoiano.cinemafirebase.filme;

import java.time.Instant;
import java.util.List;

public record Filme(String id, String titulo, String sinopse, String diretor, int duracaoMin,
        Classificacao classificacao, List<String> generos, Status status, String posterUrl,
        double mediaAvaliacao, long totalAvaliacoes, Instant criadoEm) {

    public enum Status {
        EM_BREVE, EM_CARTAZ, ENCERRADO
    }
}
