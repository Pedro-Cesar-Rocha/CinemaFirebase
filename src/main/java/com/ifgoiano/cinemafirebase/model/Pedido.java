package com.ifgoiano.cinemafirebase.model;

import lombok.Builder;

import java.time.Instant;
import java.util.List;

@Builder
public record Pedido(String id, String clienteId, List<Item> itens, long totalCentavos, Status status,
        Instant criadoEm) implements Documento {

    /** Nome e preco sao copiados para o pedido nao mudar se o produto mudar. */
    public record Item(String produtoId, String nome, long quantidade, long precoCentavos) {
    }

    public enum Status {
        PENDENTE, ENTREGUE, CANCELADO
    }
}
