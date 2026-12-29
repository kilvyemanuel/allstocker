package com.allstocker.sales.application.dtos;

import com.allstocker.finance.application.dtos.ParcelaRequest;
import jakarta.validation.Valid;
import jakarta.validation.constraints.*;

import java.math.BigDecimal;
import java.util.List;
import java.util.UUID;

public record VendaRequest(
        UUID clienteId,
        @PositiveOrZero @Digits(integer = 10, fraction = 2) BigDecimal desconto,
        @NotEmpty List<@NotNull @Valid ItemRequest> itens,
        @NotNull List<@NotNull @Valid PagamentoRequest> pagamentos,
        List<@NotNull @Valid ParcelaRequest> parcelas
) {}
