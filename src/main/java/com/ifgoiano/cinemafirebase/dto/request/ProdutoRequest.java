package com.ifgoiano.cinemafirebase.dto.request;

import com.ifgoiano.cinemafirebase.model.Produto;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;

public record ProdutoRequest(@NotBlank String nome, @NotNull Produto.Categoria categoria, @Min(1) long precoCentavos,
        @Min(0) long estoque, boolean ativo) {
}
