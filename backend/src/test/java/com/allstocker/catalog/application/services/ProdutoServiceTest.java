package com.allstocker.catalog.application.services;

import com.allstocker.catalog.application.dtos.ProdutoRequest;
import com.allstocker.catalog.application.dtos.ProdutoResponse;
import com.allstocker.catalog.domain.entities.Categoria;
import com.allstocker.catalog.domain.entities.Produto;
import com.allstocker.catalog.infrastructure.repositories.ProdutoRepository;
import com.allstocker.shared.exception.ConflitoException;
import com.allstocker.shared.exception.NaoEncontradoException;
import com.allstocker.shared.exception.RegraDeNegocioException;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;

import java.math.BigDecimal;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class ProdutoServiceTest {

    @Mock
    private ProdutoRepository produtoRepository;

    @Mock
    private CategoriaService categoriaService;

    @InjectMocks
    private ProdutoService produtoService;

    @Test
    void deveListarProdutosSemFiltros() {
        Pageable pageable = PageRequest.of(0, 10);
        Produto produto = criarProduto(UUID.randomUUID(), "SKU-1", "Coca-Cola", true);

        when(produtoRepository.findAll(pageable)).thenReturn(new PageImpl<>(List.of(produto)));

        Page<ProdutoResponse> resultado = produtoService.listar(null, null, pageable);

        assertThat(resultado.getContent()).hasSize(1);
        assertThat(resultado.getContent().getFirst().sku()).isEqualTo("SKU-1");
        verify(produtoRepository).findAll(pageable);
    }

    @Test
    void deveListarProdutosFiltrandoPorBusca() {
        Pageable pageable = PageRequest.of(0, 10);
        Produto produto = criarProduto(UUID.randomUUID(), "SKU-1", "Coca-Cola", true);

        when(produtoRepository.findByNomeContainingIgnoreCase("Coca", pageable))
                .thenReturn(new PageImpl<>(List.of(produto)));

        Page<ProdutoResponse> resultado = produtoService.listar("  Coca  ", null, pageable);

        assertThat(resultado.getContent()).hasSize(1);
        verify(produtoRepository).findByNomeContainingIgnoreCase("Coca", pageable);
    }

    @Test
    void deveListarProdutosFiltrandoPorCategoria() {
        UUID categoriaId = UUID.randomUUID();
        Pageable pageable = PageRequest.of(0, 10);
        Produto produto = criarProduto(UUID.randomUUID(), "SKU-1", "Coca-Cola", true);

        when(produtoRepository.findByCategoriaId(categoriaId, pageable))
                .thenReturn(new PageImpl<>(List.of(produto)));

        Page<ProdutoResponse> resultado = produtoService.listar(null, categoriaId, pageable);

        assertThat(resultado.getContent()).hasSize(1);
        verify(produtoRepository).findByCategoriaId(categoriaId, pageable);
    }

    @Test
    void deveListarProdutosFiltrandoPorBuscaECategoria() {
        UUID categoriaId = UUID.randomUUID();
        Pageable pageable = PageRequest.of(0, 10);
        Produto p1 = criarProduto(UUID.randomUUID(), "SKU-1", "Coca-Cola 2L", true);

        when(produtoRepository.findByCategoriaIdAndNomeContainingIgnoreCase(categoriaId, "coca", pageable))
                .thenReturn(new PageImpl<>(List.of(p1)));

        Page<ProdutoResponse> resultado = produtoService.listar("coca", categoriaId, pageable);

        assertThat(resultado.getContent()).hasSize(1);
        assertThat(resultado.getContent().getFirst().sku()).isEqualTo("SKU-1");
        verify(produtoRepository).findByCategoriaIdAndNomeContainingIgnoreCase(categoriaId, "coca", pageable);
    }

    @Test
    void deveBuscarProdutoPorId() {
        UUID id = UUID.randomUUID();
        Produto produto = criarProduto(id, "SKU-1", "Arroz", true);

        when(produtoRepository.findById(id)).thenReturn(Optional.of(produto));

        ProdutoResponse response = produtoService.buscar(id);

        assertThat(response.id()).isEqualTo(id);
        assertThat(response.nome()).isEqualTo("Arroz");
    }

    @Test
    void deveCriarProdutoComSaldoECustoZerados() {
        UUID categoriaId = UUID.randomUUID();
        UUID produtoId = UUID.randomUUID();
        Categoria categoria = new Categoria();
        categoria.setId(categoriaId);
        categoria.setNome("Mercearia");

        ProdutoRequest request = new ProdutoRequest(
                "  SKU-10  ",
                " 7891000 ",
                "  Feijão  ",
                " UN ",
                categoriaId,
                new BigDecimal("8.50"),
                new BigDecimal("5.00"),
                null
        );

        when(produtoRepository.existsBySku("SKU-10")).thenReturn(false);
        when(produtoRepository.findByCodigoBarras("7891000")).thenReturn(Optional.empty());
        when(categoriaService.buscarEntidade(categoriaId)).thenReturn(categoria);
        when(produtoRepository.save(any(Produto.class))).thenAnswer(inv -> {
            Produto p = inv.getArgument(0);
            p.setId(produtoId);
            return p;
        });

        ProdutoResponse response = produtoService.criar(request);

        assertThat(response.id()).isEqualTo(produtoId);
        assertThat(response.sku()).isEqualTo("SKU-10");
        assertThat(response.ativo()).isTrue();
        verify(produtoRepository).save(any(Produto.class));
    }

    @Test
    void deveLancarConflitoAoCriarProdutoComSkuDuplicado() {
        ProdutoRequest request = new ProdutoRequest(
                "SKU-10",
                null,
                "Feijão",
                "UN",
                null,
                BigDecimal.TEN,
                BigDecimal.ONE,
                true
        );

        when(produtoRepository.existsBySku("SKU-10")).thenReturn(true);

        assertThatThrownBy(() -> produtoService.criar(request))
                .isInstanceOf(ConflitoException.class);

        verify(produtoRepository, never()).save(any());
    }

    @Test
    void deveAtualizarProdutoIgnorandoProprioIdNaValidacaoDeSku() {
        UUID id = UUID.randomUUID();
        Produto existente = criarProduto(id, "SKU-OLD", "Antigo", true);

        ProdutoRequest request = new ProdutoRequest(
                "SKU-NEW",
                null,
                "Novo",
                "UN",
                null,
                new BigDecimal("12.00"),
                BigDecimal.ONE,
                false
        );

        when(produtoRepository.findById(id)).thenReturn(Optional.of(existente));
        when(produtoRepository.findBySku("SKU-NEW")).thenReturn(Optional.of(existente));
        when(produtoRepository.saveAndFlush(existente)).thenReturn(existente);

        ProdutoResponse response = produtoService.atualizar(id, request);

        assertThat(response.sku()).isEqualTo("SKU-NEW");
        assertThat(response.ativo()).isFalse();
    }

    @Test
    void deveLancarConflitoAoAtualizarParaSkuDeOutroProduto() {
        UUID id = UUID.randomUUID();
        Produto existente = criarProduto(id, "SKU-1", "Produto 1", true);
        Produto outro = criarProduto(UUID.randomUUID(), "SKU-2", "Produto 2", true);

        ProdutoRequest request = new ProdutoRequest(
                "SKU-2",
                null,
                "Produto 1",
                "UN",
                null,
                BigDecimal.TEN,
                BigDecimal.ONE,
                true
        );

        when(produtoRepository.findById(id)).thenReturn(Optional.of(existente));
        when(produtoRepository.findBySku("SKU-2")).thenReturn(Optional.of(outro));

        assertThatThrownBy(() -> produtoService.atualizar(id, request))
                .isInstanceOf(ConflitoException.class);

        verify(produtoRepository, never()).saveAndFlush(any());
    }

    @Test
    void deveBuscarEntidadeOuLancarNaoEncontrado() {
        UUID id = UUID.randomUUID();
        when(produtoRepository.findById(id)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> produtoService.buscarEntidade(id))
                .isInstanceOf(NaoEncontradoException.class);
    }

    @Test
    void deveRetornarProdutoEmBuscarParaVendaQuandoAtivo() {
        UUID id = UUID.randomUUID();
        Produto ativo = criarProduto(id, "SKU-1", "Café", true);
        when(produtoRepository.findById(id)).thenReturn(Optional.of(ativo));

        Produto resultado = produtoService.buscarParaVenda(id);

        assertThat(resultado.getId()).isEqualTo(id);
    }

    @Test
    void deveLancarRegraDeNegocioAoBuscarParaVendaProdutoInativo() {
        UUID id = UUID.randomUUID();
        Produto inativo = criarProduto(id, "SKU-1", "Café", false);
        when(produtoRepository.findById(id)).thenReturn(Optional.of(inativo));

        assertThatThrownBy(() -> produtoService.buscarParaVenda(id))
                .isInstanceOf(RegraDeNegocioException.class);
    }

    @Test
    void deveVerificarExistsBySku() {
        when(produtoRepository.existsBySku("SKU-1")).thenReturn(true);

        assertThat(produtoService.existsBySku("  SKU-1  ")).isTrue();
        assertThat(produtoService.existsBySku("   ")).isFalse();
        assertThat(produtoService.existsBySku(null)).isFalse();
    }

    private Produto criarProduto(UUID id, String sku, String nome, boolean ativo) {
        Produto produto = new Produto();
        produto.setId(id);
        produto.setSku(sku);
        produto.setNome(nome);
        produto.setUnidade("UN");
        produto.setPrecoVenda(BigDecimal.TEN);
        produto.setCustoMedio(BigDecimal.ZERO);
        produto.setSaldo(BigDecimal.ZERO);
        produto.setEstoqueMinimo(BigDecimal.ZERO);
        produto.setAtivo(ativo);
        return produto;
    }
}