package com.allstocker.catalog.application.dtos;

import com.allstocker.catalog.domain.entities.Categoria;
import com.allstocker.catalog.domain.entities.Produto;

import java.math.BigDecimal;
import java.util.UUID;

public record ProdutoResponse(UUID id, String sku, String codigoBarras, String nome, String unidade,
                              UUID categoriaId, String nomeCategoria, BigDecimal precoVenda,
                              BigDecimal estoqueMinimo, BigDecimal custoMedio, BigDecimal saldo,
                              Boolean ativo, Long versao) {

    public static ProdutoResponse from(Produto produto) {
        Categoria categoria = produto.getCategoria();

        return new ProdutoResponse(
                produto.getId(),
                produto.getSku(),
                produto.getCodigoBarras(),
                produto.getNome(),
                produto.getUnidade(),
                categoria != null ? categoria.getId() : null,
                categoria != null ? categoria.getNome() : null,
                produto.getPrecoVenda(),
                produto.getEstoqueMinimo(),
                produto.getCustoMedio(),
                produto.getSaldo(),
                produto.getAtivo(),
                produto.getVersao()
        );
    }
}