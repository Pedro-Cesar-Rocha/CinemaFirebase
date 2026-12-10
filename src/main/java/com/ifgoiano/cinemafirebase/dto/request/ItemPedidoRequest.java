package com.ifgoiano.cinemafirebase.dto.request;

import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;

public record ItemPedidoRequest(@NotBlank String produtoId, @Min(1) @Max(20) long quantidade) {
}
