package com.allstocker.finance.application.services;

import com.allstocker.finance.application.dtos.ParcelaRequest;
import com.allstocker.finance.domain.entities.Titulo;
import com.allstocker.finance.domain.enums.StatusTitulo;
import com.allstocker.finance.domain.enums.TipoTitulo;
import com.allstocker.finance.infrastructure.repositories.TituloRepository;
import com.allstocker.partner.domain.entities.Fornecedor;
import com.allstocker.purchase.domain.entities.Compra;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class FinanceiroServiceTest {

    @Mock private TituloRepository tituloRepository;

    @InjectMocks private FinanceiroService financeiroService;

    @Test
    void deveGerarTituloAPagarParaCadaParcelaEmOrdemDeVencimento() {
        Fornecedor fornecedor = new Fornecedor();
        fornecedor.setNome("Fornecedor teste");

        Compra compra = new Compra();
        compra.setFornecedor(fornecedor);

        ParcelaRequest parcelaMaisTarde = new ParcelaRequest(
                LocalDate.of(2030, 2, 10),
                new BigDecimal("60.00")
        );

        ParcelaRequest parcelaMaisCedo = new ParcelaRequest(
                LocalDate.of(2030, 1, 10),
                new BigDecimal("40.00")
        );

        when(tituloRepository.save(any(Titulo.class)))
                .thenAnswer(invocacao -> invocacao.getArgument(0));

        financeiroService.gerarTitulosCompra(
                compra,
                List.of(parcelaMaisTarde, parcelaMaisCedo)
        );

        ArgumentCaptor<Titulo> tituloCaptor =
                ArgumentCaptor.forClass(Titulo.class);

        verify(tituloRepository, times(2)).save(tituloCaptor.capture());

        List<Titulo> titulos = tituloCaptor.getAllValues();

        assertAll(
                () -> assertEquals(TipoTitulo.PAGAR, titulos.get(0).getTipo()),
                () -> assertEquals(StatusTitulo.ABERTO, titulos.get(0).getStatus()),
                () -> assertSame(compra, titulos.get(0).getCompra()),
                () -> assertSame(fornecedor, titulos.get(0).getFornecedor()),
                () -> assertEquals(1, titulos.get(0).getParcela()),
                () -> assertEquals(new BigDecimal("40.00"), titulos.get(0).getValor()),
                () -> assertEquals(LocalDate.of(2030, 1, 10), titulos.get(0).getVencimento()),
                () -> assertEquals(2, titulos.get(1).getParcela()),
                () -> assertEquals(new BigDecimal("60.00"), titulos.get(1).getValor()),
                () -> assertEquals(LocalDate.of(2030, 2, 10), titulos.get(1).getVencimento())
        );
    }
}