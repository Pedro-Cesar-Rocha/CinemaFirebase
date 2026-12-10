package com.ifgoiano.cinemafirebase.dto.request;

import jakarta.validation.Valid;
import jakarta.validation.constraints.NotEmpty;

import java.util.List;

public record PedidoRequest(@NotEmpty List<@Valid ItemPedidoRequest> itens) {
}
