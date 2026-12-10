package com.ifgoiano.cinemafirebase.bomboniere;

public record Produto(String id, String nome, Categoria categoria, long precoCentavos, long estoque,
        boolean ativo) {

    public enum Categoria {
        PIPOCA, BEBIDA, DOCE, COMBO
    }
}
