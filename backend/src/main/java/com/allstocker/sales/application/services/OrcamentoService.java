package com.allstocker.sales.application.services;

import com.allstocker.auth.infrastructure.repositories.UsuarioRepository;
import com.allstocker.catalog.domain.entities.Produto;
import com.allstocker.catalog.infrastructure.repositories.ProdutoRepository;
import com.allstocker.partner.domain.entities.Cliente;
import com.allstocker.partner.infrastructure.repositories.ClienteRepository;
import com.allstocker.sales.application.dtos.*;
import com.allstocker.sales.domain.entities.ItemOrcamento;
import com.allstocker.sales.domain.entities.Orcamento;
import com.allstocker.sales.domain.enums.StatusOrcamento;
import com.allstocker.sales.infrastructure.repositories.OrcamentoRepository;
import com.allstocker.shared.config.AppProperties;
import com.allstocker.shared.exception.ConflitoException;
import com.allstocker.shared.exception.NaoEncontradoException;
import com.allstocker.shared.exception.RegraDeNegocioException;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.GrantedAuthority;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.Clock;
import java.time.LocalDate;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

@Service
@RequiredArgsConstructor
public class OrcamentoService {

    private final OrcamentoRepository orcamentoRepository;
    private final ProdutoRepository produtoRepository;
    private final ClienteRepository clienteRepository;
    private final UsuarioRepository usuarioRepository;
    private final AppProperties properties;
    private final Clock clock;
    private final VendaService vendaService;

    private void validarData(LocalDate validade) {
        if (validade.isBefore(LocalDate.now(clock))) {
            throw new RegraDeNegocioException(
                    "A validade do orçamento não pode estar no passado"
            );
        }
    }

    private void validarDesconto(BigDecimal desconto, BigDecimal subtotal) {
        if (desconto.signum() < 0 || desconto.compareTo(subtotal) > 0) {
            throw new RegraDeNegocioException(
                    "O desconto deve estar entre zero e o subtotal"
            );
        }

        if (usuarioEhAdmin()) {
            return;
        }

        BigDecimal limite = subtotal
                .multiply(properties.descontoMaximoVendedor())
                .movePointLeft(2);

        if (desconto.compareTo(limite) > 0) {
            throw new RegraDeNegocioException(
                    "Desconto acima do limite permitido"
            );
        }
    }

    private boolean usuarioEhAdmin() {
        Authentication authentication =
                SecurityContextHolder.getContext().getAuthentication();

        if (authentication == null) {
            return false;
        }

        return authentication.getAuthorities().stream()
                .map(GrantedAuthority::getAuthority)
                .anyMatch("ROLE_ADMIN"::equals);
    }

    private Map<UUID, Produto> buscarProdutos(List<ItemRequest> itens) {
        Map<UUID, Produto> produtos = new HashMap<>();

        itens.stream()
                .map(ItemRequest::produtoId)
                .distinct()
                .sorted(Comparator.naturalOrder())
                .forEach(produtoId -> {
                    Produto produto = produtoRepository.findById(produtoId)
                            .orElseThrow(() ->
                                    new NaoEncontradoException(
                                            "Produto não encontrado: " + produtoId
                                    ));

                    if (!Boolean.TRUE.equals(produto.getAtivo())) {
                        throw new RegraDeNegocioException(
                                "Produto inativo: " + produto.getSku()
                        );
                    }

                    produtos.put(produtoId, produto);
                });

        return produtos;
    }

    private Cliente buscarClienteSeInformado(UUID clienteId) {
        if (clienteId == null) {
            return null;
        }

        Cliente cliente = clienteRepository.findById(clienteId)
                .orElseThrow(() ->
                        new NaoEncontradoException("Cliente não encontrado"));

        if (!cliente.isAtivo()) {
            throw new RegraDeNegocioException("Cliente inativo");
        }

        return cliente;
    }

    private BigDecimal adicionarItens(
            Orcamento orcamento,
            List<ItemRequest> itensRequest,
            Map<UUID, Produto> produtos
    ) {
        BigDecimal subtotal = BigDecimal.ZERO;

        for (ItemRequest itemRequest : itensRequest) {
            Produto produto = produtos.get(itemRequest.produtoId());
            BigDecimal precoUnitario = produto.getPrecoVenda();

            ItemOrcamento item = new ItemOrcamento();
            item.setOrcamento(orcamento);
            item.setProduto(produto);
            item.setQuantidade(itemRequest.quantidade());
            item.setPrecoUnitario(precoUnitario);

            orcamento.getItens().add(item);

            subtotal = subtotal.add(itemRequest.quantidade()
                    .multiply(precoUnitario)
                    .setScale(2, RoundingMode.HALF_UP));
        }

        return subtotal;
    }

    private OrcamentoResponse paraResponse(Orcamento orcamento) {
        List<ItemOrcamentoResponse> itens = orcamento.getItens().stream()
                .map(ItemOrcamentoResponse::fromEntity)
                .toList();

        UUID clienteId = orcamento.getCliente() == null
                ? null
                : orcamento.getCliente().getId();

        return new OrcamentoResponse(
                orcamento.getId(),
                clienteId,
                orcamento.getValidade(),
                orcamento.getStatus(),
                orcamento.getDesconto(),
                orcamento.getTotal(),
                orcamento.getCriadoEm(),
                itens
        );
    }

    private void validarAbertoEValido(Orcamento orcamento) {
        if (orcamento.getStatus() != StatusOrcamento.ABERTO) {
            throw new ConflitoException(
                    "Somente orçamento aberto pode ser alterado ou convertido"
            );
        }

        if (orcamento.getValidade().isBefore(LocalDate.now(clock))) {
            throw new ConflitoException("Orçamento expirado");
        }
    }

    @Transactional
    public OrcamentoResponse criar(OrcamentoRequest request, UUID usuarioId) {
        validarData(request.validade());

        Cliente cliente = buscarClienteSeInformado(request.clienteId());
        Map<UUID, Produto> produtos = buscarProdutos(request.itens());

        BigDecimal desconto = request.desconto() == null
                ? BigDecimal.ZERO
                : request.desconto();

        Orcamento orcamento = new Orcamento();
        orcamento.setCliente(cliente);
        orcamento.setUsuario(usuarioRepository.getReferenceById(usuarioId));
        orcamento.setValidade(request.validade());
        orcamento.setStatus(StatusOrcamento.ABERTO);
        orcamento.setDesconto(desconto);

        BigDecimal subtotal = adicionarItens(orcamento, request.itens(), produtos);
        validarDesconto(desconto, subtotal);

        orcamento.setTotal(subtotal.subtract(desconto));

        return paraResponse(orcamentoRepository.save(orcamento));
    }

    @Transactional(readOnly = true)
    public Page<OrcamentoResponse> listar(Pageable pageable) {
        return orcamentoRepository.findAll(pageable)
                .map(this::paraResponse);
    }

    @Transactional(readOnly = true)
    public OrcamentoResponse buscar(UUID id) {
        return paraResponse(orcamentoRepository.findById(id)
                .orElseThrow(() ->
                        new NaoEncontradoException("Orçamento não encontrado")
                ));
    }

    @Transactional
    public OrcamentoResponse atualizar(UUID id, OrcamentoRequest request) {
        Orcamento orcamento = travarOrcamento(id);
        validarAbertoEValido(orcamento);
        validarData(request.validade());

        Cliente cliente = buscarClienteSeInformado(request.clienteId());
        Map<UUID, Produto> produtos = buscarProdutos(request.itens());

        BigDecimal desconto = request.desconto() == null
                ? BigDecimal.ZERO
                : request.desconto();

        orcamento.getItens().clear();

        orcamento.setCliente(cliente);
        orcamento.setValidade(request.validade());
        orcamento.setDesconto(desconto);

        BigDecimal subtotal = adicionarItens(orcamento, request.itens(), produtos);
        validarDesconto(desconto, subtotal);

        orcamento.setTotal(subtotal.subtract(desconto));

        return paraResponse(orcamentoRepository.save(orcamento));
    }

    @Transactional
    public OrcamentoResponse cancelar(UUID id) {
        Orcamento orcamento = travarOrcamento(id);
        validarAbertoEValido(orcamento);

        orcamento.setStatus(StatusOrcamento.CANCELADO);

        return paraResponse(orcamentoRepository.save(orcamento));
    }
    @Transactional
    public VendaResponse converter(UUID id, ConversaoRequest request, UUID usuarioId) {
        Orcamento orcamento = travarOrcamento(id);
        validarAbertoEValido(orcamento);

        orcamento.setStatus(StatusOrcamento.CONVERTIDO);

        return vendaService.converter(orcamento, request, usuarioId);
    }

    private Orcamento travarOrcamento(UUID id) {
        return orcamentoRepository.findByIdForUpdate(id)
                .orElseThrow(() ->
                        new NaoEncontradoException("Orçamento não encontrado"));
    }
}
