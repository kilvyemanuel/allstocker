package com.allstocker.inventory.application.dtos;

import com.allstocker.inventory.domain.entities.MovimentacaoEstoque;
import com.allstocker.inventory.domain.enums.TipoMovimentacao;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.UUID;

public record MovimentacaoResponse(
        UUID id,
        UUID produtoId,
        TipoMovimentacao tipo,
        BigDecimal quantidade,
        BigDecimal saldoResultante,
        String origemTipo,
        UUID origemId,
        String motivo,
        UUID usuarioId,
        Instant criadoEm
) {
    public static MovimentacaoResponse de(MovimentacaoEstoque m) {
        return new MovimentacaoResponse(
                m.getId(), m.getProduto().getId(), m.getTipo(), m.getQuantidade(),
                m.getSaldoResultante(), m.getOrigemTipo(), m.getOrigemId(),
                m.getMotivo(), m.getUsuario().getId(), m.getCriadoEm()
        );
    }
}
