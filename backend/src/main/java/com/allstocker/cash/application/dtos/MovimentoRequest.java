package com.allstocker.cash.application.dtos;

import com.allstocker.cash.domain.enums.TipoMovimentoCaixa;
import jakarta.validation.constraints.Digits;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;

import java.math.BigDecimal;

public record MovimentoRequest(
        @NotNull TipoMovimentoCaixa tipo,
        @NotNull @Positive @Digits(integer = 10, fraction = 2) BigDecimal valor
) {}
