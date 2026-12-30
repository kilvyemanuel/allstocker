package com.allstocker.finance.application.dtos;

import com.allstocker.finance.domain.entities.Titulo;
import com.allstocker.finance.domain.enums.StatusTitulo;
import com.allstocker.finance.domain.enums.TipoTitulo;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.UUID;

public record TituloResponse(
        UUID id,
        TipoTitulo tipo,
        UUID clienteId,
        UUID fornecedorId,
        UUID vendaId,
        UUID compraId,
        int parcela,
        BigDecimal valor,
        BigDecimal saldoAberto,
        LocalDate vencimento,
        StatusTitulo status
) {
    public static TituloResponse de(Titulo titulo) {
        return new TituloResponse(
                titulo.getId(),
                titulo.getTipo(),
                titulo.getCliente() == null ? null : titulo.getCliente().getId(),
                titulo.getFornecedor() == null ? null : titulo.getFornecedor().getId(),
                titulo.getVenda() == null ? null : titulo.getVenda().getId(),
                titulo.getCompra() == null ? null : titulo.getCompra().getId(),
                titulo.getParcela(),
                titulo.getValor(),
                titulo.getSaldoAberto(),
                titulo.getVencimento(),
                titulo.getStatus()
        );
    }
}