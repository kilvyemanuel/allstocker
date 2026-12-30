package com.allstocker.sales.application.services;

import java.util.Comparator;
import com.allstocker.shared.exception.ConflitoException;
import com.allstocker.sales.domain.entities.ItemVenda;
import com.allstocker.finance.application.services.FinanceiroService;
import java.util.stream.Stream;
import com.allstocker.auth.infrastructure.repositories.UsuarioRepository;
import com.allstocker.cash.application.services.CaixaService;
import com.allstocker.catalog.domain.entities.Produto;
import com.allstocker.catalog.infrastructure.repositories.ProdutoRepository;
import com.allstocker.inventory.application.services.EstoqueService;
import com.allstocker.inventory.domain.valueobjects.Origem;
import com.allstocker.partner.domain.entities.Cliente;
import com.allstocker.partner.infrastructure.repositories.ClienteRepository;
import com.allstocker.sales.application.dtos.*;
import com.allstocker.finance.application.dtos.ParcelaRequest;
import com.allstocker.sales.domain.entities.Orcamento;
import com.allstocker.sales.domain.entities.Venda;
import com.allstocker.sales.infrastructure.repositories.VendaRepository;
import com.allstocker.shared.config.AppProperties;
import com.allstocker.shared.exception.NaoEncontradoException;
import com.allstocker.shared.exception.RegraDeNegocioException;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.Clock;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

@Service
@RequiredArgsConstructor
@Transactional
public class VendaService {
    private final VendaRepository vendaRepository;
    private final ProdutoRepository produtoRepository;
    private final ClienteRepository clienteRepository;
    private final UsuarioRepository usuarioRepository;
    private final EstoqueService estoqueService;
    private final CaixaService caixaService;
    private final FinanceiroService financeiroService;
    private final AppProperties properties;
    private final Clock clock;

    public VendaResponse confirmar(VendaRequest req, UUID usuarioId, boolean admin) {
        var venda = Venda.nova(cliente(req.clienteId()),
                usuarioRepository.getReferenceById(usuarioId), clock.instant());

        // Trava os produtos sempre na mesma ordem, para evitar deadlock
        var produtos = travarProdutos(req.itens().stream().map(ItemRequest::produtoId).toList());
        req.itens().forEach(i -> venda.adicionarItem(produtos.get(i.produtoId()), i.quantidade()));

        aplicarDesconto(venda, req.desconto(), admin);
        return concluir(venda, req.pagamentos(), req.parcelas(), usuarioId);
    }

    public VendaResponse converter(Orcamento orcamento, ConversaoRequest req, UUID usuarioId) {
        var venda = Venda.nova(orcamento.getCliente(),
                usuarioRepository.getReferenceById(usuarioId), clock.instant());

        var produtos = travarProdutos(orcamento.getItens().stream()
                .map(i -> i.getProduto().getId()).toList());
        orcamento.getItens().forEach(i -> venda.adicionarItem(
                produtos.get(i.getProduto().getId()), i.getQuantidade(), i.getPrecoUnitario()));

        // O desconto já foi validado quando o orçamento foi salvo
        venda.aplicarDesconto(orcamento.getDesconto());
        venda.vincularOrcamento(orcamento);

        return concluir(venda, req.pagamentos(), req.parcelas(), usuarioId);
    }

    private VendaResponse concluir(Venda venda, List<PagamentoRequest> pagamentos,
                                   List<ParcelaRequest> informadas, UUID usuarioId) {
        List<ParcelaRequest> parcelas = informadas == null ? List.of() : informadas;

        if (!parcelas.isEmpty() && venda.getCliente() == null)
            throw new RegraDeNegocioException("Venda a prazo exige cliente");

        validarSoma(venda, pagamentos, parcelas);
        pagamentos.forEach(p -> venda.adicionarPagamento(p.forma(), p.valor()));

        var caixa = pagamentos.isEmpty() ? null : caixaService.travarCaixaAberto(usuarioId);
        venda.vincularCaixa(caixa);
        vendaRepository.save(venda); // gera o id usado como origem das movimentações

        var origem = new Origem("VENDA", venda.getId(), usuarioId, null);
        venda.getItens().forEach(i ->
                estoqueService.movimentar(i.getProduto().getId(), i.getQuantidade().negate(), origem));
        pagamentos.forEach(p ->
                caixaService.registrarVenda(caixa, venda.getId(), p.forma(), p.valor()));
        financeiroService.gerarParcelas(venda, parcelas);

        return VendaResponse.de(venda);
    }

    public VendaResponse cancelar(UUID id, UUID usuarioId) {
        var venda = vendaRepository.findByIdForUpdate(id)
                .orElseThrow(() -> new NaoEncontradoException("Venda não encontrada"));
        if (!venda.confirmada())
            throw new ConflitoException("A venda já está cancelada");

        // Ordem das travas: títulos, produtos e caixa
        financeiroService.cancelarParcelas(venda);

        var origem = new Origem("VENDA", venda.getId(), usuarioId, null);
        venda.getItens().stream()
                .sorted(Comparator.comparing((ItemVenda i) -> i.getProduto().getId()))
                .forEach(i -> estoqueService.movimentar(i.getProduto().getId(), i.getQuantidade(), origem));

        // A devolução sai do caixa aberto de quem cancela, não do caixa original
        if (!venda.getPagamentos().isEmpty()) {
            var caixa = caixaService.travarCaixaAberto(usuarioId);
            venda.getPagamentos().forEach(p ->
                    caixaService.registrarDevolucao(caixa, venda.getId(), p.getForma(), p.getValor()));
        }

        venda.cancelar();
        return VendaResponse.de(venda);
    }

    @Transactional(readOnly = true)
    public Page<VendaResponse> listar(Pageable pageable) {
        return vendaRepository.findAll(pageable).map(VendaResponse::de);
    }

    @Transactional(readOnly = true)
    public VendaResponse buscar(UUID id) {
        return vendaRepository.findById(id).map(VendaResponse::de)
                .orElseThrow(() -> new NaoEncontradoException("Venda não encontrada"));
    }

    private Cliente cliente(UUID id) {
        if (id == null) return null;
        var cliente = clienteRepository.findById(id)
                .orElseThrow(() -> new NaoEncontradoException("Cliente não encontrado"));
        if (!cliente.isAtivo()) throw new RegraDeNegocioException("Cliente inativo");
        return cliente;
    }

    private Map<UUID, Produto> travarProdutos(List<UUID> ids) {
        var produtos = new HashMap<UUID, Produto>();
        ids.stream().distinct().sorted().forEach(id -> produtos.put(id, travarProduto(id)));
        return produtos;
    }

    private Produto travarProduto(UUID id) {
        var produto = produtoRepository.findByIdForUpdate(id)
                .orElseThrow(() -> new NaoEncontradoException("Produto não encontrado"));
        if (!Boolean.TRUE.equals(produto.getAtivo()))
            throw new RegraDeNegocioException("Produto inativo: " + produto.getSku());
        return produto;
    }

    private void aplicarDesconto(Venda venda, BigDecimal desconto, boolean admin) {
        if (desconto == null) return;
        var subtotal = venda.subtotal();
        var limite = subtotal.multiply(properties.descontoMaximoVendedor()).movePointLeft(2);
        if (desconto.compareTo(subtotal) > 0 || (!admin && desconto.compareTo(limite) > 0))
            throw new RegraDeNegocioException("Desconto acima do permitido");

        venda.aplicarDesconto(desconto);
    }

    private void validarSoma(Venda venda, List<PagamentoRequest> pagamentos,
                             List<ParcelaRequest> parcelas) {
        var soma = Stream.concat(
                        pagamentos.stream().map(PagamentoRequest::valor),
                        parcelas.stream().map(ParcelaRequest::valor))
                .reduce(BigDecimal.ZERO, BigDecimal::add);

        if (soma.compareTo(venda.getTotal()) != 0)
            throw new RegraDeNegocioException(
                    "Pagamentos e parcelas devem somar o total: " + venda.getTotal());
    }
}
