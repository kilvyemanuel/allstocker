package com.allstocker.purchase.application.dtos;

import com.allstocker.finance.application.dtos.ParcelaRequest;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;

import java.time.LocalDate;
import java.util.List;
import java.util.UUID;

public record CompraRequest(
        @NotNull UUID fornecedorId,
        @NotNull LocalDate data,
        @NotEmpty List<@NotNull @Valid ItemCompraRequest> itens,
        @NotEmpty List<@NotNull @Valid ParcelaRequest> parcelas
) {}