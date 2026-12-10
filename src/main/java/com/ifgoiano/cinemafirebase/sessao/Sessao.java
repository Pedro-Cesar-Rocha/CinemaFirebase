package com.ifgoiano.cinemafirebase.sessao;

import java.time.Instant;

public record Sessao(String id, String filmeId, String filmeTitulo, String salaId, String salaNome,
        Instant inicio, Instant fim, Formato formato, Idioma idioma, long precoCentavos, Status status,
        int capacidade, long assentosVendidos) {

    public enum Formato {
        F2D, F3D
    }

    public enum Idioma {
        DUBLADO, LEGENDADO, NACIONAL
    }

    public enum Status {
        ABERTA, CANCELADA, ENCERRADA
    }
}
