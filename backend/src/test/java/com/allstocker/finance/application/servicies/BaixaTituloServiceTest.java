package com.allstocker.finance.application.servicies;

import com.allstocker.cash.application.services.CaixaService;
import com.allstocker.cash.domain.entities.Caixa;
import com.allstocker.cash.domain.enums.FormaPagamento;
import com.allstocker.cash.domain.enums.TipoMovimentoCaixa;
import com.allstocker.finance.application.dtos.BaixaTituloRequest;
import com.allstocker.finance.application.services.FinanceiroService;
import com.allstocker.finance.domain.entities.BaixaTitulo;
import com.allstocker.finance.domain.entities.Titulo;
import com.allstocker.finance.domain.enums.StatusTitulo;
import com.allstocker.finance.infrastructure.repositories.BaixaTituloRepository;
import com.allstocker.finance.infrastructure.repositories.TituloRepository;
import com.allstocker.partner.domain.entities.Fornecedor;
import com.allstocker.purchase.domain.entities.Compra;
import com.allstocker.shared.exception.ConflitoException;
import com.allstocker.shared.exception.RegraDeNegocioException;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.test.util.ReflectionTestUtils;
import com.allstocker.sales.domain.entities.Venda;
import com.allstocker.shared.exception.NaoEncontradoException;

import java.math.BigDecimal;
import java.time.Clock;
import java.time.Instant;
import java.time.LocalDate;
import java.util.Optional;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class BaixaTituloServiceTest {

    @Mock private TituloRepository tituloRepository;
    @Mock private BaixaTituloRepository baixaTituloRepository;
    @Mock private CaixaService caixaService;
    @Mock private Clock clock;

    @InjectMocks private FinanceiroService financeiroService;

    private final UUID tituloId = UUID.randomUUID();
    private final UUID usuarioId = UUID.randomUUID();

    @BeforeEach
    void configurarRelogio() {
        lenient().when(clock.instant())
                .thenReturn(Instant.parse("2030-01-15T12:00:00Z"));

        lenient().when(baixaTituloRepository.save(any(BaixaTitulo.class)))
                .thenAnswer(invocacao -> {
                    BaixaTitulo baixa = invocacao.getArgument(0);
                    ReflectionTestUtils.setField(baixa, "id", UUID.randomUUID());
                    return baixa;
                });
    }

    @Test
    void deveRegistrarBaixaParcialEAtualizarSaldo() {
        Titulo titulo = tituloPagar("100.00");
        when(tituloRepository.findByIdForUpdate(tituloId))
                .thenReturn(Optional.of(titulo));

        BaixaTituloRequest request = new BaixaTituloRequest(
                new BigDecimal("40.00"),
                new BigDecimal("5.00"),
                new BigDecimal("2.00"),
                FormaPagamento.PIX,
                null
        );

        var response = financeiroService.baixar(
                tituloId, request, usuarioId, false
        );

        assertEquals(new BigDecimal("60.00"), response.saldoAberto());
        assertEquals(StatusTitulo.PARCIAL, response.statusTitulo());

        ArgumentCaptor<BaixaTitulo> captor =
                ArgumentCaptor.forClass(BaixaTitulo.class);
        verify(baixaTituloRepository).save(captor.capture());

        assertEquals(new BigDecimal("40.00"), captor.getValue().getValor());
        assertEquals(new BigDecimal("5.00"), captor.getValue().getJuros());
        assertEquals(new BigDecimal("2.00"), captor.getValue().getDesconto());
        verifyNoInteractions(caixaService);
    }

    @Test
    void deveMarcarTituloComoPagoQuandoBaixaQuitarSaldo() {
        Titulo titulo = tituloPagar("100.00");
        when(tituloRepository.findByIdForUpdate(tituloId))
                .thenReturn(Optional.of(titulo));

        BaixaTituloRequest request = new BaixaTituloRequest(
                new BigDecimal("100.00"),
                null,
                null,
                FormaPagamento.DINHEIRO,
                null
        );

        var response = financeiroService.baixar(
                tituloId, request, usuarioId, false
        );

        assertEquals(0, response.saldoAberto().compareTo(BigDecimal.ZERO));
        assertEquals(StatusTitulo.PAGO, response.statusTitulo());
    }

    @Test
    void deveRecusarBaixaMaiorQueSaldoAberto() {
        Titulo titulo = tituloPagar("100.00");
        when(tituloRepository.findByIdForUpdate(tituloId))
                .thenReturn(Optional.of(titulo));

        BaixaTituloRequest request = new BaixaTituloRequest(
                new BigDecimal("100.01"),
                null,
                null,
                FormaPagamento.DINHEIRO,
                null
        );

        assertThrows(
                RegraDeNegocioException.class,
                () -> financeiroService.baixar(
                        tituloId, request, usuarioId, false
                )
        );

        assertEquals(new BigDecimal("100.00"), titulo.getSaldoAberto());
        verify(baixaTituloRepository, never()).save(any(BaixaTitulo.class));
    }

    @Test
    void deveRecusarBaixaDeTituloCancelado() {
        Titulo titulo = tituloPagar("100.00");
        ReflectionTestUtils.setField(titulo, "status", StatusTitulo.CANCELADO);

        when(tituloRepository.findByIdForUpdate(tituloId))
                .thenReturn(Optional.of(titulo));

        BaixaTituloRequest request = new BaixaTituloRequest(
                new BigDecimal("10.00"),
                null,
                null,
                FormaPagamento.DINHEIRO,
                null
        );

        assertThrows(
                ConflitoException.class,
                () -> financeiroService.baixar(
                        tituloId, request, usuarioId, false
                )
        );

        verify(baixaTituloRepository, never()).save(any(BaixaTitulo.class));
    }

    @Test
    void deveRegistrarSaidaNoCaixaAoBaixarTituloAPagar() {
        Titulo titulo = tituloPagar("100.00");
        Caixa caixa = mock(Caixa.class);
        UUID caixaId = UUID.randomUUID();

        when(tituloRepository.findByIdForUpdate(tituloId))
                .thenReturn(Optional.of(titulo));
        when(caixaService.travarCaixaParaBaixa(caixaId, usuarioId, false))
                .thenReturn(caixa);

        BaixaTituloRequest request = new BaixaTituloRequest(
                new BigDecimal("40.00"),
                new BigDecimal("5.00"),
                null,
                FormaPagamento.PIX,
                caixaId
        );

        financeiroService.baixar(tituloId, request, usuarioId, false);

        verify(caixaService).registrarBaixaTitulo(
                eq(caixa),
                any(UUID.class),
                eq(TipoMovimentoCaixa.PAGAMENTO),
                eq(FormaPagamento.PIX),
                eq(new BigDecimal("-45.00"))
        );
    }

    private Titulo tituloPagar(String valor) {
        Compra compra = new Compra();
        compra.setFornecedor(new Fornecedor());

        return Titulo.aPagar(
                compra,
                1,
                new BigDecimal(valor),
                LocalDate.of(2030, 2, 1)
        );
    }
    @Test
    void deveFalharQuandoTituloNaoExiste() {
        when(tituloRepository.findByIdForUpdate(tituloId))
                .thenReturn(Optional.empty());

        BaixaTituloRequest request = new BaixaTituloRequest(
                new BigDecimal("10.00"),
                null,
                null,
                FormaPagamento.PIX,
                null
        );

        assertThrows(
                NaoEncontradoException.class,
                () -> financeiroService.baixar(
                        tituloId, request, usuarioId, false
                )
        );

        verifyNoInteractions(caixaService);
        verifyNoInteractions(baixaTituloRepository);
    }

    @Test
    void deveRecusarBaixaDeTituloPago() {
        Titulo titulo = tituloPagar("100.00");
        ReflectionTestUtils.setField(titulo, "status", StatusTitulo.PAGO);
        ReflectionTestUtils.setField(titulo, "saldoAberto", BigDecimal.ZERO);

        when(tituloRepository.findByIdForUpdate(tituloId))
                .thenReturn(Optional.of(titulo));

        BaixaTituloRequest request = new BaixaTituloRequest(
                new BigDecimal("10.00"),
                null,
                null,
                FormaPagamento.PIX,
                null
        );

        assertThrows(
                ConflitoException.class,
                () -> financeiroService.baixar(
                        tituloId, request, usuarioId, false
                )
        );

        verifyNoInteractions(caixaService);
        verify(baixaTituloRepository, never()).save(any(BaixaTitulo.class));
    }

    @Test
    void deveRegistrarEntradaNoCaixaAoBaixarTituloAReceber() {
        UUID caixaId = UUID.randomUUID();
        Caixa caixa = mock(Caixa.class);

        Titulo titulo = Titulo.aReceber(
                mock(Venda.class),
                1,
                new BigDecimal("100.00"),
                LocalDate.of(2030, 2, 1)
        );

        when(tituloRepository.findByIdForUpdate(tituloId))
                .thenReturn(Optional.of(titulo));
        when(caixaService.travarCaixaParaBaixa(caixaId, usuarioId, false))
                .thenReturn(caixa);

        BaixaTituloRequest request = new BaixaTituloRequest(
                new BigDecimal("40.00"),
                new BigDecimal("5.00"),
                new BigDecimal("2.00"),
                FormaPagamento.PIX,
                caixaId
        );

        financeiroService.baixar(tituloId, request, usuarioId, false);

        verify(caixaService).registrarBaixaTitulo(
                eq(caixa),
                any(UUID.class),
                eq(TipoMovimentoCaixa.RECEBIMENTO),
                eq(FormaPagamento.PIX),
                eq(new BigDecimal("43.00"))
        );
    }
}