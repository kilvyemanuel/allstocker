package com.allstocker.inventory.application.dtos;

import jakarta.validation.constraints.*;

import java.math.BigDecimal;
import java.util.UUID;

public record AjusteRequest(
        @NotNull UUID produtoId,
        @NotNull @PositiveOrZero @Digits(integer = 9, fraction = 3) BigDecimal saldoContado,
        @NotBlank @Size(max = 255) String motivo
) {}
