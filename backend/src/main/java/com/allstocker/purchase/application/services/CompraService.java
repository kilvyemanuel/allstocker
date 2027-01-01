package com.allstocker.purchase.application.services;

import com.allstocker.catalog.domain.entities.Produto;
import com.allstocker.catalog.infrastructure.repositories.ProdutoRepository;
import com.allstocker.finance.application.dtos.ParcelaRequest;
import com.allstocker.finance.application.services.FinanceiroService;
import com.allstocker.inventory.application.services.EstoqueService;
import com.allstocker.inventory.domain.valueobjects.Origem;
import com.allstocker.partner.domain.entities.Fornecedor;
import com.allstocker.partner.infrastructure.repositories.FornecedorRepository;
import com.allstocker.purchase.application.dtos.CompraRequest;
import com.allstocker.purchase.application.dtos.CompraResponse;
import com.allstocker.purchase.application.dtos.ItemCompraRequest;
import com.allstocker.purchase.application.dtos.ItemCompraResponse;
import com.allstocker.purchase.domain.entities.Compra;
import com.allstocker.purchase.domain.entities.ItemCompra;
import com.allstocker.purchase.domain.enums.StatusCompra;
import com.allstocker.purchase.infrastructure.repositories.CompraRepository;
import com.allstocker.shared.exception.ConflitoException;
import com.allstocker.shared.exception.NaoEncontradoException;
import com.allstocker.shared.exception.RegraDeNegocioException;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

@Service
@RequiredArgsConstructor
public class CompraService {

    private final CompraRepository compraRepository;
    private final FornecedorRepository fornecedorRepository;
    private final ProdutoRepository produtoRepository;
    private final EstoqueService estoqueService;
    private final FinanceiroService financeiroService;

    @Transactional
    public CompraResponse registrar(CompraRequest request, UUID usuarioId) {
        Fornecedor fornecedor = fornecedorRepository.findById(request.fornecedorId())
                .orElseThrow(() ->
                        new NaoEncontradoException("Fornecedor não encontrado"));

        if (!fornecedor.isAtivo()) {
            throw new RegraDeNegocioException(
                    "Não é possível registrar uma compra com fornecedor inativo"
            );
        }

        Compra compra = new Compra();
        compra.setFornecedor(fornecedor);
        compra.setData(request.data());
        compra.setStatus(StatusCompra.CONFIRMADA);
        compra.setUsuarioId(usuarioId);

        List<ItemCompraRequest> itensOrdenados = request.itens().stream()
                .sorted(Comparator.comparing(ItemCompraRequest::produtoId))
                .toList();

        Map<UUID, BigDecimal> saldosAcumulados = new HashMap<>();
        Map<UUID, BigDecimal> custosMediosAcumulados = new HashMap<>();
        Map<UUID, Produto> produtos = new HashMap<>();

        BigDecimal total = BigDecimal.ZERO;

        for (ItemCompraRequest itemRequest : itensOrdenados) {
            UUID produtoId = itemRequest.produtoId();

            Produto produto = produtos.computeIfAbsent(
                    produtoId,
                    id -> produtoRepository.findByIdForUpdate(id)
                            .orElseThrow(() ->
                                    new NaoEncontradoException(
                                            "Produto não encontrado"
                                    ))
            );

            if (!Boolean.TRUE.equals(produto.getAtivo())) {
                throw new RegraDeNegocioException(
                        "Produto inativo para compra: " + produto.getSku()
                );
            }

            BigDecimal saldoAnterior = saldosAcumulados.getOrDefault(
                    produtoId,
                    produto.getSaldo()
            );

            BigDecimal custoMedioAnterior = custosMediosAcumulados.getOrDefault(
                    produtoId,
                    produto.getCustoMedio()
            );

            BigDecimal custoMedioNovo = calcularCustoMedio(
                    saldoAnterior,
                    custoMedioAnterior,
                    itemRequest.quantidade(),
                    itemRequest.custoUnitario()
            );

            BigDecimal saldoNovo = saldoAnterior.add(itemRequest.quantidade());

            saldosAcumulados.put(produtoId, saldoNovo);
            custosMediosAcumulados.put(produtoId, custoMedioNovo);

            produto.setCustoMedio(custoMedioNovo);

            ItemCompra item = new ItemCompra();
            item.setCompra(compra);
            item.setProduto(produto);
            item.setQuantidade(itemRequest.quantidade());
            item.setCustoUnitario(itemRequest.custoUnitario());

            compra.getItens().add(item);
            total = total.add(item.calcularSubtotal());
        }

        BigDecimal totalCompra = total.setScale(2, RoundingMode.HALF_UP);

        compra.setTotal(totalCompra);
        validarParcelas(request.parcelas(), totalCompra);

        Compra compraSalva = compraRepository.save(compra);

        financeiroService.gerarTitulosCompra(
                compraSalva,
                request.parcelas()
        );

        for (ItemCompraRequest itemRequest : itensOrdenados) {
            estoqueService.movimentar(
                    itemRequest.produtoId(),
                    itemRequest.quantidade(),
                    new Origem(
                            "COMPRA",
                            compraSalva.getId(),
                            usuarioId,
                            null
                    )
            );
        }

        return converter(compraSalva);
    }

    @Transactional
    public CompraResponse cancelar(UUID id, UUID usuarioId) {
        Compra compra = compraRepository.findByIdForUpdate(id)
                .orElseThrow(() ->
                        new NaoEncontradoException("Compra não encontrada"));

        if (compra.getStatus() != StatusCompra.CONFIRMADA) {
            throw new ConflitoException("A compra já está cancelada");
        }

        financeiroService.cancelarParcelas(compra);

        // Sem saldo suficiente, o estoque recusa e a transação é desfeita
        // O custo médio não é recalculado nesta versão
        Origem origem = new Origem("COMPRA", compra.getId(), usuarioId, null);
        compra.getItens().stream()
                .sorted(Comparator.comparing((ItemCompra item) -> item.getProduto().getId()))
                .forEach(item -> estoqueService.movimentar(
                        item.getProduto().getId(),
                        item.getQuantidade().negate(),
                        origem
                ));

        compra.setStatus(StatusCompra.CANCELADA);
        return converter(compra);
    }

    @Transactional(readOnly = true)
    public Page<CompraResponse> listar(Pageable pageable) {
        return compraRepository.findAll(pageable)
                .map(this::converter);
    }

    @Transactional(readOnly = true)
    public CompraResponse buscar(UUID id) {
        Compra compra = compraRepository.findById(id)
                .orElseThrow(() ->
                        new NaoEncontradoException("Compra não encontrada"));

        return converter(compra);
    }

    private BigDecimal calcularCustoMedio(
            BigDecimal saldoAtual,
            BigDecimal custoMedioAtual,
            BigDecimal quantidadeComprada,
            BigDecimal custoNovo
    ) {
        BigDecimal quantidadeTotal = saldoAtual.add(quantidadeComprada);

        if (quantidadeTotal.signum() <= 0) {
            throw new ConflitoException(
                    "O saldo após a compra precisa ser maior que zero"
            );
        }

        BigDecimal valorEstoqueAtual = saldoAtual.multiply(custoMedioAtual);
        BigDecimal valorCompra = quantidadeComprada.multiply(custoNovo);

        return valorEstoqueAtual
                .add(valorCompra)
                .divide(quantidadeTotal, 4, RoundingMode.HALF_UP);
    }

    private CompraResponse converter(Compra compra) {
        List<ItemCompraResponse> itens = compra.getItens()
                .stream()
                .map(item -> new ItemCompraResponse(
                        item.getId(),
                        item.getProduto().getId(),
                        item.getProduto().getNome(),
                        item.getQuantidade(),
                        item.getCustoUnitario()
                ))
                .toList();

        return new CompraResponse(
                compra.getId(),
                compra.getFornecedor().getNome(),
                compra.getData(),
                compra.getTotal(),
                compra.getStatus(),
                itens
        );
    }

    private void validarParcelas(
            List<ParcelaRequest> parcelas,
            BigDecimal totalCompra
    ) {
        BigDecimal somaParcelas = parcelas.stream()
                .map(ParcelaRequest::valor)
                .reduce(BigDecimal.ZERO, BigDecimal::add);

        if (somaParcelas.compareTo(totalCompra) != 0) {
            throw new RegraDeNegocioException(
                    "A soma das parcelas deve ser igual ao total da compra"
            );
        }
    }
}