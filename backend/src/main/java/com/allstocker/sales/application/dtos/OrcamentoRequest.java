package com.allstocker.sales.application.dtos;

import jakarta.validation.Valid;
import jakarta.validation.constraints.*;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;
import java.util.UUID;


public record OrcamentoRequest(
        UUID clienteId,

        @NotNull
        @FutureOrPresent
        LocalDate validade,

        @NotNull
        @DecimalMin("0.00")
        BigDecimal desconto,

        @NotEmpty
        List<@Valid ItemRequest> itens



) {}
