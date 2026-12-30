package com.allstocker.finance.application.dtos;

import com.allstocker.cash.domain.enums.FormaPagamento;
import jakarta.validation.constraints.Digits;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.PositiveOrZero;

import java.math.BigDecimal;
import java.util.UUID;

public record BaixaTituloRequest(
        @NotNull
        @Positive
        @Digits(integer = 10, fraction = 2)
        BigDecimal valor,

        @PositiveOrZero
        @Digits(integer = 10, fraction = 2)
        BigDecimal juros,

        @PositiveOrZero
        @Digits(integer = 10, fraction = 2)
        BigDecimal desconto,

        @NotNull
        FormaPagamento forma,

        UUID caixaId
) {}