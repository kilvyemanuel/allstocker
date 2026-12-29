package com.allstocker.purchase.application.dtos;

import java.math.BigDecimal;
import java.util.UUID;

public record ItemCompraResponse(

        UUID id,
        UUID produtoId,
        String produtoNome,
        BigDecimal quantidade,
        BigDecimal custoUnitario

) {}