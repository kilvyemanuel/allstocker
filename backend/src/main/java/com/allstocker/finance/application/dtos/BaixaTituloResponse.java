package com.allstocker.finance.application.dtos;

import com.allstocker.cash.domain.enums.FormaPagamento;
import com.allstocker.finance.domain.entities.BaixaTitulo;
import com.allstocker.finance.domain.enums.StatusTitulo;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.UUID;

public record BaixaTituloResponse(
        UUID id,
        UUID tituloId,
        UUID caixaId,
        BigDecimal valor,
        BigDecimal juros,
        BigDecimal desconto,
        FormaPagamento forma,
        Instant criadoEm,
        BigDecimal saldoAberto,
        StatusTitulo statusTitulo
) {
    public static BaixaTituloResponse de(BaixaTitulo baixa) {
        return new BaixaTituloResponse(
                baixa.getId(),
                baixa.getTitulo().getId(),
                baixa.getCaixa() == null ? null : baixa.getCaixa().getId(),
                baixa.getValor(),
                baixa.getJuros(),
                baixa.getDesconto(),
                baixa.getForma(),
                baixa.getCriadoEm(),
                baixa.getTitulo().getSaldoAberto(),
                baixa.getTitulo().getStatus()
        );
    }
}