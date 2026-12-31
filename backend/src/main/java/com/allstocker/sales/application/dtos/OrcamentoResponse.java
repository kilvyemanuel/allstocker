package com.allstocker.sales.application.dtos;

import com.allstocker.sales.domain.enums.StatusOrcamento;

import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDate;
import java.util.List;
import java.util.UUID;

public record OrcamentoResponse(
        UUID id,
        UUID clienteId,
        LocalDate validade,
        StatusOrcamento status,
        BigDecimal desconto,
        BigDecimal total,
        Instant criadoEm,
        List<ItemOrcamentoResponse> itens
) {}
