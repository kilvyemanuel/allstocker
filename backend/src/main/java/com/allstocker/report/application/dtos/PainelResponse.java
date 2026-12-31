package com.allstocker.report.application.dtos;

import java.math.BigDecimal;

// Campo nulo: o perfil não pode ver a informação
public record PainelResponse(
        BigDecimal vendasDoDia,
        Long qtdVendasDoDia,
        Boolean caixaAberto,
        BigDecimal saldoCaixa,
        Long titulosVencendo,
        Long titulosVencidos,
        Long produtosEstoqueBaixo
) {}
