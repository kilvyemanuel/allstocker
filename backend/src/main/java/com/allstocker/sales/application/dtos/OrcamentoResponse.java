package com.allstocker.sales.application.dtos;

import com.allstocker.sales.domain.entities.Orcamento;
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
)
{
    public static OrcamentoResponse fromEntity(Orcamento orcamento) {
        List<ItemOrcamentoResponse> itensResponse = orcamento.getItens().stream()
                .map(ItemOrcamentoResponse::fromEntity)
                .toList();

        return new OrcamentoResponse(
                orcamento.getId(),
                orcamento.getCliente().getId(),
                orcamento.getValidade(),
                orcamento.getStatus(),
                orcamento.getDesconto(),
                orcamento.getTotal(),
                orcamento.getCriadoEm(),
                itensResponse
        );
    }
}
