package com.allstocker.purchase.application.dtos;

import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Digits;
import jakarta.validation.constraints.NotNull;

import java.math.BigDecimal;
import java.util.UUID;

public record ItemCompraRequest(

        @NotNull
        UUID produtoId,

        @NotNull
        @DecimalMin("0.001")
        @Digits(integer = 9, fraction = 3)
        BigDecimal quantidade,

        @NotNull
        @DecimalMin("0.0000")
        @Digits(integer = 8, fraction = 4)
        BigDecimal custoUnitario

) {}