package com.allstocker.catalog.application.dtos;

import jakarta.validation.constraints.*;

import java.math.BigDecimal;
import java.util.UUID;

public record ProdutoRequest(@NotBlank @Size(max = 40) String sku,
                             @Size(max = 20) String codigoBarras,
                             @NotBlank @Size(max = 160) String nome,
                             @NotBlank @Size(max = 6) String unidade,
                             UUID categoriaId,
                             @NotNull @PositiveOrZero @Digits(integer = 10, fraction = 2) BigDecimal precoVenda,
                             @PositiveOrZero @Digits(integer = 9, fraction = 3) BigDecimal estoqueMinimo,
                             Boolean ativo) {
}
