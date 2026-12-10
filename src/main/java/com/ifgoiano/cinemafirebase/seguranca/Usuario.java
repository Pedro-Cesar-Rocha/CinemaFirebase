package com.ifgoiano.cinemafirebase.seguranca;

public record Usuario(String uid, String email, String nome, Papel papel) {

    public boolean equipe() {
        return papel == Papel.ADMIN || papel == Papel.ATENDENTE;
    }

    public boolean admin() {
        return papel == Papel.ADMIN;
    }
}
