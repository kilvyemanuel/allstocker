package com.allstocker.purchase.application.services;

import com.allstocker.catalog.domain.entities.Produto;
import com.allstocker.catalog.infrastructure.repositories.ProdutoRepository;
import com.allstocker.finance.application.dtos.ParcelaRequest;
import com.allstocker.finance.application.services.FinanceiroService;
import com.allstocker.inventory.application.services.EstoqueService;
import com.allstocker.partner.domain.entities.Fornecedor;
import com.allstocker.partner.infrastructure.repositories.FornecedorRepository;
import com.allstocker.purchase.application.dtos.CompraRequest;
import com.allstocker.purchase.application.dtos.ItemCompraRequest;
import com.allstocker.purchase.domain.entities.Compra;
import com.allstocker.purchase.infrastructure.repositories.CompraRepository;
import com.allstocker.shared.exception.RegraDeNegocioException;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class CompraServiceTest {

    @Mock private CompraRepository compraRepository;
    @Mock private FornecedorRepository fornecedorRepository;
    @Mock private ProdutoRepository produtoRepository;
    @Mock private EstoqueService estoqueService;
    @Mock private FinanceiroService financeiroService;

    @InjectMocks private CompraService compraService;

    @Test
    void deveRegistrarCompraEGerarTitulosDasParcelas() {
        UUID fornecedorId = UUID.randomUUID();
        UUID produtoId = UUID.randomUUID();
        UUID usuarioId = UUID.randomUUID();

        Fornecedor fornecedor = new Fornecedor();
        fornecedor.setId(fornecedorId);
        fornecedor.setAtivo(true);
        fornecedor.setNome("Fornecedor teste");

        Produto produto = new Produto();
        produto.setId(produtoId);
        produto.setSku("SKU-1");
        produto.setNome("Produto teste");
        produto.setAtivo(true);
        produto.setSaldo(BigDecimal.ZERO);
        produto.setCustoMedio(BigDecimal.ZERO);

        when(fornecedorRepository.findById(fornecedorId))
                .thenReturn(Optional.of(fornecedor));
        when(produtoRepository.findByIdForUpdate(produtoId))
                .thenReturn(Optional.of(produto));
        when(compraRepository.save(any(Compra.class)))
                .thenAnswer(invocacao -> invocacao.getArgument(0));

        BigDecimal quantidade = new BigDecimal("2");
        List<ParcelaRequest> parcelas = List.of(
                new ParcelaRequest(
                        LocalDate.of(2030, 1, 10),
                        new BigDecimal("4.00")
                ),
                new ParcelaRequest(
                        LocalDate.of(2030, 2, 10),
                        new BigDecimal("6.00")
                )
        );

        CompraRequest request = new CompraRequest(
                fornecedorId,
                LocalDate.of(2030, 1, 1),
                List.of(new ItemCompraRequest(
                        produtoId,
                        quantidade,
                        new BigDecimal("5.00")
                )),
                parcelas
        );

        var response = compraService.registrar(request, usuarioId);

        assertEquals(new BigDecimal("10.00"), response.total());

        ArgumentCaptor<Compra> compraCaptor =
                ArgumentCaptor.forClass(Compra.class);
        verify(compraRepository).save(compraCaptor.capture());

        assertEquals(new BigDecimal("10.00"), compraCaptor.getValue().getTotal());
        assertEquals(fornecedor, compraCaptor.getValue().getFornecedor());

        verify(financeiroService).gerarTitulosCompra(
                compraCaptor.getValue(),
                parcelas
        );

        verify(estoqueService).movimentar(
                eq(produtoId),
                eq(quantidade),
                any()
        );
    }

    @Test
    void deveRecusarParcelasCujaSomaNaoBateComTotalDaCompra() {
        UUID fornecedorId = UUID.randomUUID();
        UUID produtoId = UUID.randomUUID();
        UUID usuarioId = UUID.randomUUID();

        Fornecedor fornecedor = new Fornecedor();
        fornecedor.setId(fornecedorId);
        fornecedor.setAtivo(true);

        Produto produto = new Produto();
        produto.setId(produtoId);
        produto.setSku("SKU-1");
        produto.setNome("Produto teste");
        produto.setAtivo(true);
        produto.setSaldo(BigDecimal.ZERO);
        produto.setCustoMedio(BigDecimal.ZERO);

        when(fornecedorRepository.findById(fornecedorId))
                .thenReturn(Optional.of(fornecedor));
        when(produtoRepository.findByIdForUpdate(produtoId))
                .thenReturn(Optional.of(produto));

        CompraRequest request = new CompraRequest(
                fornecedorId,
                LocalDate.of(2030, 1, 1),
                List.of(new ItemCompraRequest(
                        produtoId,
                        new BigDecimal("2"),
                        new BigDecimal("5.00")
                )),
                List.of(new ParcelaRequest(
                        LocalDate.of(2030, 1, 10),
                        new BigDecimal("9.00")
                ))
        );

        assertThrows(
                RegraDeNegocioException.class,
                () -> compraService.registrar(request, usuarioId)
        );

        verify(compraRepository, never()).save(any(Compra.class));
        verifyNoInteractions(financeiroService, estoqueService);
    }
}