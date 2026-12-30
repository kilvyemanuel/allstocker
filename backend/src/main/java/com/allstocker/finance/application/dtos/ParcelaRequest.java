package com.allstocker.finance.application.dtos;

import jakarta.validation.constraints.Digits;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;

import java.math.BigDecimal;
import java.time.LocalDate;

public record ParcelaRequest(
        @NotNull LocalDate vencimento,
        @NotNull @Positive @Digits(integer = 10, fraction = 2) BigDecimal valor
) {}
