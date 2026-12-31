package com.allstocker.finance.application.services;

import com.allstocker.cash.application.services.CaixaService;
import com.allstocker.finance.application.dtos.TituloResponse;
import com.allstocker.finance.domain.entities.Titulo;
import com.allstocker.finance.domain.enums.StatusTitulo;
import com.allstocker.finance.domain.enums.TipoTitulo;
import com.allstocker.finance.infrastructure.repositories.BaixaTituloRepository;
import com.allstocker.finance.infrastructure.repositories.TituloRepository;
import com.allstocker.partner.domain.entities.Fornecedor;
import com.allstocker.purchase.domain.entities.Compra;
import com.allstocker.shared.exception.NaoEncontradoException;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.PageRequest;
import org.springframework.test.util.ReflectionTestUtils;

import java.math.BigDecimal;
import java.time.Clock;
import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneOffset;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class FinanceiroConsultaTituloServiceTest {

    @Mock
    private TituloRepository tituloRepository;

    @Mock
    private BaixaTituloRepository baixaTituloRepository;

    @Mock
    private CaixaService caixaService;

    private FinanceiroService financeiroService;

    private final Clock clock = Clock.fixed(
            Instant.parse("2030-01-15T12:00:00Z"),
            ZoneOffset.UTC
    );

    @BeforeEach
    void configurarService() {
        financeiroService = new FinanceiroService(
                tituloRepository,
                baixaTituloRepository,
                caixaService,
                clock
        );
    }

    @Test
    void deveListarTitulosComFiltrosEMapearParaResponse() {
        var pageable = PageRequest.of(0, 10);
        Titulo titulo = tituloPagar("100.00");
        UUID tituloId = UUID.randomUUID();
        ReflectionTestUtils.setField(titulo, "id", tituloId);

        when(tituloRepository.buscarComFiltros(
                TipoTitulo.PAGAR,
                StatusTitulo.ABERTO,
                true,
                LocalDate.of(2030, 1, 15),
                pageable
        )).thenReturn(new PageImpl<>(List.of(titulo), pageable, 1));

        var resposta = financeiroService.listarTitulos(
                TipoTitulo.PAGAR,
                StatusTitulo.ABERTO,
                true,
                pageable
        );

        assertEquals(1, resposta.getTotalElements());

        TituloResponse item = resposta.getContent().getFirst();

        assertAll(
                () -> assertEquals(tituloId, item.id()),
                () -> assertEquals(TipoTitulo.PAGAR, item.tipo()),
                () -> assertEquals(StatusTitulo.ABERTO, item.status()),
                () -> assertEquals(new BigDecimal("100.00"), item.valor()),
                () -> assertEquals(new BigDecimal("100.00"), item.saldoAberto())
        );

        verify(tituloRepository).buscarComFiltros(
                TipoTitulo.PAGAR,
                StatusTitulo.ABERTO,
                true,
                LocalDate.of(2030, 1, 15),
                pageable
        );
    }

    @Test
    void deveBuscarTituloPorId() {
        UUID tituloId = UUID.randomUUID();
        Titulo titulo = tituloPagar("75.00");
        ReflectionTestUtils.setField(titulo, "id", tituloId);

        when(tituloRepository.findById(tituloId))
                .thenReturn(Optional.of(titulo));

        TituloResponse resposta = financeiroService.buscarTitulo(tituloId);

        assertEquals(tituloId, resposta.id());
        assertEquals(TipoTitulo.PAGAR, resposta.tipo());
        assertEquals(new BigDecimal("75.00"), resposta.saldoAberto());
    }

    @Test
    void deveFalharQuandoTituloNaoExisteNaConsulta() {
        UUID tituloId = UUID.randomUUID();

        when(tituloRepository.findById(tituloId))
                .thenReturn(Optional.empty());

        assertThrows(
                NaoEncontradoException.class,
                () -> financeiroService.buscarTitulo(tituloId)
        );
    }

    private Titulo tituloPagar(String valor) {
        Fornecedor fornecedor = new Fornecedor();

        Compra compra = new Compra();
        compra.setFornecedor(fornecedor);

        return Titulo.aPagar(
                compra,
                1,
                new BigDecimal(valor),
                LocalDate.of(2030, 2, 1)
        );
    }
}