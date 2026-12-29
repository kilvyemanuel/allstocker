package com.allstocker.sales.application.dtos;

import jakarta.validation.constraints.Digits;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;

import java.math.BigDecimal;
import java.util.UUID;

public record ItemRequest(
        @NotNull UUID produtoId,
        @NotNull @Positive @Digits(integer = 9, fraction = 3) BigDecimal quantidade
) {}
