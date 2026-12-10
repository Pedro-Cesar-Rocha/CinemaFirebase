package com.ifgoiano.cinemafirebase.security;

import com.ifgoiano.cinemafirebase.model.Papel;

/** Usuario autenticado pelo token do Firebase. */
public record Usuario(String uid, String email, String nome, Papel papel) {

    public boolean equipe() {
        return papel == Papel.ADMIN || papel == Papel.ATENDENTE;
    }

    public boolean admin() {
        return papel == Papel.ADMIN;
    }
}
