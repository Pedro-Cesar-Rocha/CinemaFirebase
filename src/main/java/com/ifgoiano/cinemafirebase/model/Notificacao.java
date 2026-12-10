package com.ifgoiano.cinemafirebase.model;

import java.time.Instant;

public record Notificacao(String id, String titulo, String corpo, boolean lida, Instant criadoEm)
        implements Documento {
}
