package com.allstocker.sales.application.dtos;

import com.allstocker.sales.domain.entities.ItemOrcamento;

import java.math.BigDecimal;
import java.util.UUID;

public record ItemOrcamentoResponse(
        UUID produtoId,
        String produtoNome,
        BigDecimal quantidade,
        BigDecimal precoUnitario
) {
    public static ItemOrcamentoResponse fromEntity(ItemOrcamento itemOrcamento) {
        return new ItemOrcamentoResponse(
                itemOrcamento.getProduto().getId(),
                itemOrcamento.getProduto().getNome(),
                itemOrcamento.getQuantidade(),
                itemOrcamento.getPrecoUnitario()
        );
    }
}
