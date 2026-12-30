package com.allstocker.sales.application.dtos;

import com.allstocker.finance.application.dtos.ParcelaRequest;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotNull;

import java.util.List;

public record ConversaoRequest(
        @NotNull List<@NotNull @Valid PagamentoRequest> pagamentos,
        List<@NotNull @Valid ParcelaRequest> parcelas
) {}
