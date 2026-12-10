package com.ifgoiano.cinemafirebase.bomboniere;

import java.time.Instant;
import java.util.List;

public record Pedido(String id, String clienteId, List<Item> itens, long totalCentavos, Status status,
        Instant criadoEm) {

    /** Nome e preco sao copiados para o pedido nao mudar se o produto mudar. */
    public record Item(String produtoId, String nome, long quantidade, long precoCentavos) {
    }

    public enum Status {
        PENDENTE, ENTREGUE, CANCELADO
    }
}
