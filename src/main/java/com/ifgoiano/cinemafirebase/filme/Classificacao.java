package com.ifgoiano.cinemafirebase.filme;

public enum Classificacao {
    LIVRE(0), DEZ(10), DOZE(12), QUATORZE(14), DEZESSEIS(16), DEZOITO(18);

    private final int idade;

    Classificacao(int idade) {
        this.idade = idade;
    }

    public int idade() {
        return idade;
    }
}
