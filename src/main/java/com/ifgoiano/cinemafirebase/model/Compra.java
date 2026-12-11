package com.ifgoiano.cinemafirebase.model;

import jakarta.validation.constraints.NotBlank;

/** Pedido de compra feito pelo proprio cliente: o dono do ingresso e quem esta logado. */
public record Compra(@NotBlank String sessaoId, @NotBlank String assento) {
}
