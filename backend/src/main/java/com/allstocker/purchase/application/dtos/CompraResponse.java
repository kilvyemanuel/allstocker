package com.allstocker.purchase.application.dtos;

import com.allstocker.purchase.domain.enums.StatusCompra;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;
import java.util.UUID;

public record CompraResponse(

        UUID id,
        String fornecedorNome,
        LocalDate data,
        BigDecimal total,
        StatusCompra status,
        List<ItemCompraResponse> itens

) {}