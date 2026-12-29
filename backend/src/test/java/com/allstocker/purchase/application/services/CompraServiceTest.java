package com.allstocker.purchase.application.services;

import com.allstocker.catalog.domain.entities.Produto;
import com.allstocker.catalog.infrastructure.repositories.ProdutoRepository;
import com.allstocker.inventory.application.services.EstoqueService;
import com.allstocker.inventory.domain.valueobjects.Origem;
import com.allstocker.partner.domain.entities.Fornecedor;
import com.allstocker.partner.infrastructure.repositories.FornecedorRepository;
import com.allstocker.purchase.application.dtos.CompraRequest;
import com.allstocker.purchase.application.dtos.ItemCompraRequest;
import com.allstocker.purchase.domain.entities.Compra;
import com.allstocker.purchase.domain.enums.StatusCompra;
import com.allstocker.purchase.infrastructure.repositories.CompraRepository;
import com.allstocker.shared.exception.ConflitoException;
import com.allstocker.shared.exception.NaoEncontradoException;
import com.allstocker.shared.exception.RegraDeNegocioException;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InOrder;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.PageRequest;
import org.springframework.test.util.ReflectionTestUtils;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class CompraServiceTest {

    @Mock private CompraRepository compraRepository;
    @Mock private FornecedorRepository fornecedorRepository;
    @Mock private ProdutoRepository produtoRepository;
    @Mock private EstoqueService estoqueService;

    @InjectMocks
    private CompraService service;

    private final UUID usuarioId = UUID.randomUUID();
    private final UUID fornecedorId = UUID.randomUUID();

    @Test
    void deveRegistrarCompraComTotalCustoMedioEMovimentacao() {
        UUID produtoId = UUID.randomUUID();
        fornecedor(true);
        Produto produto = produto(produtoId, "10", "5", true);
        CompraRequest request = request(item(produtoId, "10", "7"));
        salvarComId();

        assertNotNull(service.registrar(request, usuarioId));

        ArgumentCaptor<Compra> captor = ArgumentCaptor.forClass(Compra.class);
        verify(compraRepository).save(captor.capture());
        Compra compra = captor.getValue();

        assertEquals(StatusCompra.CONFIRMADA, compra.getStatus());
        assertEquals(usuarioId, compra.getUsuarioId());
        assertEquals(1, compra.getItens().size());
        assertEquals(new BigDecimal("70.00"), compra.getTotal());

        verify(produto).setCustoMedio(new BigDecimal("6.0000"));
        verify(estoqueService).movimentar(
                eq(produtoId),
                eq(new BigDecimal("10")),
                any(Origem.class)
        );
    }

    @Test
    void produtoRepetidoDeveAcumularSaldoNoCalculoDoCustoMedio() {
        UUID produtoId = UUID.randomUUID();
        fornecedor(true);
        Produto produto = produto(produtoId, "10", "5", true);

        CompraRequest request = request(
                item(produtoId, "10", "7"),
                item(produtoId, "10", "9")
        );
        salvarComId();

        service.registrar(request, usuarioId);

        verify(produto).setCustoMedio(new BigDecimal("6.0000"));
        verify(produto).setCustoMedio(new BigDecimal("7.0000"));

        verify(estoqueService, times(2)).movimentar(
                eq(produtoId),
                any(BigDecimal.class),
                any(Origem.class)
        );
    }

    @Test
    void deveArredondarCustoMedioComQuatroCasas() {
        UUID produtoId = UUID.randomUUID();
        fornecedor(true);
        Produto produto = produto(produtoId, "1", "1", true);
        CompraRequest request = request(item(produtoId, "2", "2"));
        salvarComId();

        service.registrar(request, usuarioId);

        verify(produto).setCustoMedio(new BigDecimal("1.6667"));
    }

    @Test
    void deveBloquearProdutosEmOrdemDeId() {
        UUID primeiro = new UUID(0, 1);
        UUID segundo = new UUID(0, 2);

        fornecedor(true);
        produto(primeiro, "0", "0", true);
        produto(segundo, "0", "0", true);

        CompraRequest request = request(
                item(segundo, "1", "3"),
                item(primeiro, "1", "2")
        );
        salvarComId();

        service.registrar(request, usuarioId);

        InOrder ordem = inOrder(produtoRepository);
        ordem.verify(produtoRepository).findByIdForUpdate(primeiro);
        ordem.verify(produtoRepository).findByIdForUpdate(segundo);
    }

    @Test
    void deveFalharQuandoFornecedorNaoExiste() {
        CompraRequest request = request();
        when(fornecedorRepository.findById(fornecedorId))
                .thenReturn(Optional.empty());

        assertThrows(
                NaoEncontradoException.class,
                () -> service.registrar(request, usuarioId)
        );

        verifyNoInteractions(produtoRepository, compraRepository, estoqueService);
    }

    @Test
    void deveFalharQuandoFornecedorInativo() {
        fornecedor(false);

        assertThrows(
                RegraDeNegocioException.class,
                () -> service.registrar(request(), usuarioId)
        );

        verifyNoInteractions(produtoRepository, compraRepository, estoqueService);
    }

    @Test
    void deveFalharQuandoProdutoNaoExiste() {
        UUID produtoId = UUID.randomUUID();
        fornecedor(true);

        when(produtoRepository.findByIdForUpdate(produtoId))
                .thenReturn(Optional.empty());

        assertThrows(
                NaoEncontradoException.class,
                () -> service.registrar(
                        request(item(produtoId, "1", "1")),
                        usuarioId
                )
        );

        verify(compraRepository, never()).save(any(Compra.class));
        verifyNoInteractions(estoqueService);
    }

    @Test
    void deveFalharQuandoProdutoInativo() {
        UUID produtoId = UUID.randomUUID();
        fornecedor(true);
        produto(produtoId, "1", "1", false);

        assertThrows(
                RegraDeNegocioException.class,
                () -> service.registrar(
                        request(item(produtoId, "1", "1")),
                        usuarioId
                )
        );

        verify(compraRepository, never()).save(any(Compra.class));
        verifyNoInteractions(estoqueService);
    }

    @Test
    void deveFalharQuandoSaldoAposCompraNaoForPositivo() {
        UUID produtoId = UUID.randomUUID();
        fornecedor(true);
        produto(produtoId, "-10", "5", true);

        assertThrows(
                ConflitoException.class,
                () -> service.registrar(
                        request(item(produtoId, "10", "5")),
                        usuarioId
                )
        );

        verify(compraRepository, never()).save(any(Compra.class));
        verifyNoInteractions(estoqueService);
    }

    @Test
    void deveListarComprasPaginadas() {
        PageRequest pageable = PageRequest.of(0, 10);
        when(compraRepository.findAll(pageable))
                .thenReturn(new PageImpl<>(List.of(compraExistente())));

        assertEquals(1, service.listar(pageable).getTotalElements());
    }

    @Test
    void deveBuscarCompraPorId() {
        UUID id = UUID.randomUUID();
        when(compraRepository.findById(id))
                .thenReturn(Optional.of(compraExistente()));

        assertNotNull(service.buscar(id));
    }

    @Test
    void deveFalharQuandoCompraNaoExiste() {
        UUID id = UUID.randomUUID();
        when(compraRepository.findById(id))
                .thenReturn(Optional.empty());

        assertThrows(
                NaoEncontradoException.class,
                () -> service.buscar(id)
        );
    }

    private void fornecedor(boolean ativo) {
        Fornecedor fornecedor = mock(Fornecedor.class);
        when(fornecedor.isAtivo()).thenReturn(ativo);
        when(fornecedorRepository.findById(fornecedorId))
                .thenReturn(Optional.of(fornecedor));
    }

    private Produto produto(
            UUID id,
            String saldo,
            String custoMedio,
            boolean ativo
    ) {
        Produto produto = mock(Produto.class);
        lenient().when(produto.getId()).thenReturn(id);
        lenient().when(produto.getSku()).thenReturn("SKU-" + id);
        lenient().when(produto.getNome()).thenReturn("Produto teste");
        lenient().when(produto.getSaldo())
                .thenReturn(new BigDecimal(saldo));
        lenient().when(produto.getCustoMedio())
                .thenReturn(new BigDecimal(custoMedio));
        lenient().when(produto.getAtivo()).thenReturn(ativo);

        when(produtoRepository.findByIdForUpdate(id))
                .thenReturn(Optional.of(produto));

        return produto;
    }

    private ItemCompraRequest item(
            UUID produtoId,
            String quantidade,
            String custo
    ) {
        return new ItemCompraRequest(
                produtoId,
                new BigDecimal(quantidade),
                new BigDecimal(custo)
        );
    }

    private CompraRequest request(ItemCompraRequest... itens) {
        return new CompraRequest(
                fornecedorId,
                LocalDate.of(2026, 12, 27),
                List.of(itens)
        );
    }

    private void salvarComId() {
        when(compraRepository.save(any(Compra.class)))
                .thenAnswer(invocacao -> {
                    Compra compra = invocacao.getArgument(0);
                    ReflectionTestUtils.setField(
                            compra,
                            "id",
                            UUID.randomUUID()
                    );
                    return compra;
                });
    }

    private Compra compraExistente() {
        Compra compra = new Compra();
        compra.setFornecedor(mock(Fornecedor.class));
        compra.setStatus(StatusCompra.CONFIRMADA);
        compra.setData(LocalDate.of(2026, 12, 27));
        compra.setTotal(new BigDecimal("10.00"));
        return compra;
    }
}