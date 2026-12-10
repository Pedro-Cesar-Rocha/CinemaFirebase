package com.ifgoiano.cinemafirebase.model;

import lombok.Builder;

@Builder
public record Produto(String id, String nome, Categoria categoria, long precoCentavos, long estoque,
        boolean ativo) implements Documento {

    public enum Categoria {
        PIPOCA, BEBIDA, DOCE, COMBO
    }
}
