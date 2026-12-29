package com.allstocker.sales.application.dtos;

import com.allstocker.cash.domain.enums.FormaPagamento;
import jakarta.validation.constraints.Digits;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;

import java.math.BigDecimal;

public record PagamentoRequest(
        @NotNull FormaPagamento forma,
        @NotNull @Positive @Digits(integer = 10, fraction = 2) BigDecimal valor
) {}
