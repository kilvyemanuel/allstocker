package com.allstocker.catalog.application.services;

import com.allstocker.catalog.application.dtos.ProdutoRequest;
import com.allstocker.catalog.application.dtos.ProdutoResponse;
import com.allstocker.catalog.domain.entities.Categoria;
import com.allstocker.catalog.domain.entities.Produto;
import com.allstocker.catalog.infrastructure.repositories.ProdutoRepository;
import com.allstocker.shared.ConflitoException;
import com.allstocker.shared.NaoEncontradoException;
import com.allstocker.shared.RegraDeNegocioException;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.util.List;
import java.util.UUID;

@RequiredArgsConstructor
@Service
public class ProdutoService {

    private final ProdutoRepository produtoRepository;
    private final CategoriaService categoriaService;

    @Transactional(readOnly = true)
    public Page<ProdutoResponse> listar(String busca, UUID categoriaId, Pageable pageable) {
        String termo = (busca == null || busca.isBlank()) ? null : busca.trim();

        Page<Produto> pagina;
        if (termo != null && categoriaId != null) {
            pagina = produtoRepository.findByCategoriaId(categoriaId, pageable)
                    .map(produto -> produto);
            String termoLower = termo.toLowerCase();
            List<ProdutoResponse> filtrados = pagina.getContent().stream()
                    .filter(p -> p.getNome() != null && p.getNome().toLowerCase().contains(termoLower))
                    .map(ProdutoResponse::from)
                    .toList();
            return new org.springframework.data.domain.PageImpl<>(filtrados, pageable, filtrados.size());
        }

        if (termo != null) {
            pagina = produtoRepository.findByNomeContainingIgnoreCase(termo, pageable);
        } else if (categoriaId != null) {
            pagina = produtoRepository.findByCategoriaId(categoriaId, pageable);
        } else {
            pagina = produtoRepository.findAll(pageable);
        }

        return pagina.map(ProdutoResponse::from);
    }

    @Transactional(readOnly = true)
    public ProdutoResponse buscar(UUID id) {
        return ProdutoResponse.from(buscarEntidade(id));
    }

    @Transactional
    public ProdutoResponse criar(ProdutoRequest request) {
        String skuNormalizado = request.sku().trim();

        if (existsBySku(skuNormalizado)) {
            throw new ConflitoException("Já existe um produto com o SKU informado");
        }

        String codigoNormalizado = normalizarOpcional(request.codigoBarras());
        if (codigoNormalizado != null && produtoRepository.findByCodigoBarras(codigoNormalizado).isPresent()) {
            throw new ConflitoException("Já existe um produto com o código de barras informado");
        }

        Categoria categoria = resolverCategoria(request.categoriaId());

        Produto produto = new Produto();
        aplicarDados(produto, request, skuNormalizado, codigoNormalizado, categoria);
        produto.setSaldo(BigDecimal.ZERO);
        produto.setCustoMedio(BigDecimal.ZERO);
        produto.setAtivo(request.ativo() != null ? request.ativo() : Boolean.TRUE);

        Produto salvo = produtoRepository.save(produto);
        return ProdutoResponse.from(salvo);
    }

    @Transactional
    public ProdutoResponse atualizar(UUID id, ProdutoRequest request) {
        Produto produto = buscarEntidade(id);
        String skuNormalizado = request.sku().trim();

        produtoRepository.findBySku(skuNormalizado)
                .filter(existente -> !existente.getId().equals(id))
                .ifPresent(existente -> {
                    throw new ConflitoException("Já existe outro produto com o SKU informado");
                });

        String codigoNormalizado = normalizarOpcional(request.codigoBarras());
        if (codigoNormalizado != null) {
            produtoRepository.findByCodigoBarras(codigoNormalizado)
                    .filter(existente -> !existente.getId().equals(id))
                    .ifPresent(existente -> {
                        throw new ConflitoException("Já existe outro produto com o código de barras informado");
                    });
        }

        Categoria categoria = resolverCategoria(request.categoriaId());
        aplicarDados(produto, request, skuNormalizado, codigoNormalizado, categoria);

        if (request.ativo() != null) {
            produto.setAtivo(request.ativo());
        }

        Produto salvo = produtoRepository.save(produto);
        return ProdutoResponse.from(salvo);
    }

    @Transactional(readOnly = true)
    public Produto buscarEntidade(UUID id) {
        return produtoRepository.findById(id)
                .orElseThrow(() -> new NaoEncontradoException("Produto não encontrado"));
    }

    @Transactional(readOnly = true)
    public Produto buscarParaVenda(UUID id) {
        Produto produto = buscarEntidade(id);
        if (Boolean.FALSE.equals(produto.getAtivo())) {
            throw new RegraDeNegocioException("Produto inativo para venda");
        }
        return produto;
    }

    @Transactional(readOnly = true)
    public boolean existsBySku(String sku) {
        if (sku == null || sku.isBlank()) {
            return false;
        }
        return produtoRepository.existsBySku(sku.trim());
    }

    private Categoria resolverCategoria(UUID categoriaId) {
        if (categoriaId == null) {
            return null;
        }
        return categoriaService.buscarEntidade(categoriaId);
    }

    private String normalizarOpcional(String valor) {
        if (valor == null || valor.isBlank()) {
            return null;
        }
        return valor.trim();
    }

    private void aplicarDados(
            Produto produto,
            ProdutoRequest request,
            String skuNormalizado,
            String codigoNormalizado,
            Categoria categoria
    ) {
        produto.setSku(skuNormalizado);
        produto.setCodigoBarras(codigoNormalizado);
        produto.setNome(request.nome().trim());
        produto.setUnidade(request.unidade().trim());
        produto.setCategoria(categoria);
        produto.setPrecoVenda(request.precoVenda());
        produto.setEstoqueMinimo(request.estoqueMinimo());
    }
}
