package com.allstocker.cash.application.services;

import com.allstocker.auth.infrastructure.repositories.UsuarioRepository;
import com.allstocker.cash.application.dtos.AbrirCaixaRequest;
import com.allstocker.cash.application.dtos.CaixaResponse;
import com.allstocker.cash.application.dtos.FecharCaixaRequest;
import com.allstocker.cash.application.dtos.MovimentoRequest;
import com.allstocker.cash.domain.entities.Caixa;
import com.allstocker.cash.domain.entities.MovimentoCaixa;
import com.allstocker.cash.domain.enums.FormaPagamento;
import com.allstocker.cash.domain.enums.StatusCaixa;
import com.allstocker.cash.domain.enums.TipoMovimentoCaixa;
import com.allstocker.cash.infrastructure.repositories.CaixaRepository;
import com.allstocker.cash.infrastructure.repositories.MovimentoCaixaRepository;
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
import java.time.Clock;
import java.util.Optional;
import java.util.UUID;

@Service
@RequiredArgsConstructor
@Transactional
public class CaixaService {
    private final CaixaRepository caixaRepository;
    private final MovimentoCaixaRepository movimentoRepository;
    private final UsuarioRepository usuarioRepository;
    private final Clock clock;

    public CaixaResponse abrir(AbrirCaixaRequest req, UUID operadorId) {
        if (caixaRepository.existsByOperadorIdAndStatus(operadorId, StatusCaixa.ABERTO))
            throw new ConflitoException("Você já tem um caixa aberto");

        var caixa = Caixa.abrir(usuarioRepository.getReferenceById(operadorId),
                req.saldoInicial(), clock.instant());
        return responder(caixaRepository.save(caixa));
    }

    @Transactional(readOnly = true)
    public CaixaResponse buscar(UUID id, UUID usuarioId, boolean veTodos) {
        return responder(permitido(caixaRepository.findById(id), usuarioId, veTodos));
    }

    @Transactional(readOnly = true)
    public Page<CaixaResponse> listar(UUID usuarioId, boolean veTodos, Pageable pageable) {
        var caixas = veTodos
                ? caixaRepository.findAll(pageable)
                : caixaRepository.findByOperadorId(usuarioId, pageable);
        return caixas.map(this::responder);
    }

    public CaixaResponse movimentar(UUID id, MovimentoRequest req, UUID usuarioId, boolean veTodos) {
        // A trava impede que duas sangrias usem o mesmo dinheiro
        var caixa = permitido(caixaRepository.findByIdForUpdate(id), usuarioId, veTodos);
        if (!caixa.aberto())
            throw new ConflitoException("O caixa está fechado");

        var valor = switch (req.tipo()) {
            case SUPRIMENTO -> req.valor();
            case SANGRIA -> req.valor().negate();
            default -> throw new RegraDeNegocioException("Informe SUPRIMENTO ou SANGRIA");
        };

        if (req.tipo() == TipoMovimentoCaixa.SANGRIA && req.valor().compareTo(esperado(caixa)) > 0)
            throw new RegraDeNegocioException("A sangria é maior que o dinheiro em caixa");

        movimentoRepository.save(MovimentoCaixa.emDinheiro(caixa, req.tipo(), valor, clock.instant()));
        return responder(caixa);
    }

    public CaixaResponse fechar(UUID id, FecharCaixaRequest req, UUID usuarioId, boolean veTodos) {
        // A trava impede que uma venda ou sangria entre durante a conferência
        var caixa = permitido(caixaRepository.findByIdForUpdate(id), usuarioId, veTodos);
        if (!caixa.aberto())
            throw new ConflitoException("O caixa está fechado");

        var esperado = esperado(caixa);
        var diferente = req.contado().compareTo(esperado) != 0;
        var justificativa = req.justificativa() == null || req.justificativa().isBlank()
                ? null : req.justificativa().trim();

        if (diferente && justificativa == null)
            throw new RegraDeNegocioException("Justifique a diferença de caixa");

        caixa.fechar(esperado, req.contado(), diferente ? justificativa : null, clock.instant());
        return responder(caixa);
    }

    @Transactional(propagation = Propagation.MANDATORY)
    public Caixa travarCaixaAberto(UUID operadorId) {
        return caixaRepository.findByOperadorIdAndStatus(operadorId, StatusCaixa.ABERTO)
                .orElseThrow(() -> new ConflitoException("Abra um caixa para receber o pagamento"));
    }

    @Transactional(propagation = Propagation.MANDATORY)
    public void registrarVenda(Caixa caixa, UUID vendaId, FormaPagamento forma, BigDecimal valor) {
        movimentoRepository.save(
                MovimentoCaixa.daVenda(caixa, vendaId, forma, valor, clock.instant()));
    }

    @Transactional(propagation = Propagation.MANDATORY)
    public void registrarDevolucao(Caixa caixa, UUID vendaId, FormaPagamento forma, BigDecimal valor) {
        movimentoRepository.save(
                MovimentoCaixa.devolucao(caixa, vendaId, forma, valor, clock.instant()));
    }

    // Caixa de outro operador responde como inexistente
    private Caixa permitido(Optional<Caixa> caixa, UUID usuarioId, boolean veTodos) {
        return caixa
                .filter(c -> veTodos || c.getOperador().getId().equals(usuarioId))
                .orElseThrow(() -> new NaoEncontradoException("Caixa não encontrado"));
    }

    private BigDecimal esperado(Caixa caixa) {
        return caixa.getSaldoInicial()
                .add(movimentoRepository.somarPorForma(caixa.getId(), FormaPagamento.DINHEIRO));
    }

    private CaixaResponse responder(Caixa caixa) {
        // Depois de fechado, o esperado é o que foi conferido
        return CaixaResponse.de(caixa, caixa.aberto() ? esperado(caixa) : caixa.getEsperado());
    }
}
