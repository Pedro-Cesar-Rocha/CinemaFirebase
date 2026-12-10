package com.ifgoiano.cinemafirebase.dto.request;

import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotEmpty;

import java.util.List;

/** clienteId so e considerado quando a venda e feita por um atendente ou administrador. */
public record CompraRequest(@NotBlank String sessaoId, @NotEmpty List<@Valid ItemCompraRequest> itens, String cupom,
        String clienteId) {
}
