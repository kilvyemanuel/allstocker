package com.allstocker.inventory.application.services;

import com.allstocker.auth.infrastructure.repositories.UsuarioRepository;
import com.allstocker.catalog.domain.entities.Produto;
import com.allstocker.catalog.infrastructure.repositories.ProdutoRepository;
import com.allstocker.inventory.application.dtos.*;
import com.allstocker.inventory.domain.entities.MovimentacaoEstoque;
import com.allstocker.inventory.domain.valueobjects.Origem;
import com.allstocker.inventory.infrastructure.repositories.MovimentacaoRepository;
import com.allstocker.shared.exception.ConflitoException;
import com.allstocker.shared.exception.NaoEncontradoException;
import com.allstocker.shared.exception.RegraDeNegocioException;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.util.UUID;

@Service
@RequiredArgsConstructor
public class EstoqueService {
    private final ProdutoRepository produtoRepository;
    private final MovimentacaoRepository movimentacaoRepository;
    private final UsuarioRepository usuarioRepository;

    @Transactional(propagation = Propagation.MANDATORY)
    public Produto movimentar(UUID produtoId, BigDecimal quantidade, Origem origem) {
        var produto = travar(produtoId);
        registrar(produto, quantidade, origem);
        return produto;
    }

    @Transactional
    public MovimentacaoResponse ajustar(AjusteRequest req, UUID usuarioId) {
        var produto = travar(req.produtoId());
        var diferenca = req.saldoContado().subtract(produto.getSaldo());
        if (diferenca.signum() == 0)
            throw new RegraDeNegocioException("O saldo contado é igual ao saldo atual");

        var origem = new Origem("AJUSTE", null, usuarioId, req.motivo().trim());
        return MovimentacaoResponse.de(registrar(produto, diferenca, origem));
    }

    @Transactional(readOnly = true)
    public Page<MovimentacaoResponse> extrato(UUID produtoId, Pageable pageable) {
        if (!produtoRepository.existsById(produtoId))
            throw new NaoEncontradoException("Produto não encontrado");

        return movimentacaoRepository.findByProdutoId(produtoId, pageable)
                .map(MovimentacaoResponse::de);
    }

    private Produto travar(UUID id) {
        return produtoRepository.findByIdForUpdate(id)
                .orElseThrow(() -> new NaoEncontradoException("Produto não encontrado"));
    }

    private MovimentacaoEstoque registrar(Produto produto, BigDecimal quantidade, Origem origem) {
        var novoSaldo = produto.getSaldo().add(quantidade);
        if (novoSaldo.signum() < 0)
            throw new ConflitoException("Produto %s: saldo %s, solicitado %s".formatted(
                    produto.getSku(), produto.getSaldo(), quantidade.abs()));

        produto.setSaldo(novoSaldo);

        var movimentacaoEstoque = MovimentacaoEstoque.criar(produto, origem, quantidade, novoSaldo,
                usuarioRepository.getReferenceById(origem.usuarioId()));

        return movimentacaoRepository.save(movimentacaoEstoque);
    }
}
