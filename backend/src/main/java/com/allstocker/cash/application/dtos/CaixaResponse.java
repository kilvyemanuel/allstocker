package com.allstocker.cash.application.dtos;

import com.allstocker.cash.domain.entities.Caixa;
import com.allstocker.cash.domain.enums.StatusCaixa;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.UUID;

public record CaixaResponse(
        UUID id,
        UUID operadorId,
        StatusCaixa status,
        Instant abertoEm,
        BigDecimal saldoInicial,
        BigDecimal esperado,
        Instant fechadoEm,
        BigDecimal contado,
        BigDecimal diferenca,
        String justificativa
) {
    public static CaixaResponse de(Caixa caixa, BigDecimal esperado) {
        return new CaixaResponse(caixa.getId(), caixa.getOperador().getId(),
                caixa.getStatus(), caixa.getAbertoEm(),
                caixa.getSaldoInicial(), esperado, caixa.getFechadoEm(),
                caixa.getContado(), caixa.getDiferenca(), caixa.getJustificativa());
    }
}
