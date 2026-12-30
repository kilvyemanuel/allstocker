package com.allstocker.finance.application.services;

import com.allstocker.cash.application.services.CaixaService;
import com.allstocker.cash.domain.entities.Caixa;
import com.allstocker.cash.domain.enums.TipoMovimentoCaixa;
import com.allstocker.finance.application.dtos.BaixaTituloRequest;
import com.allstocker.finance.application.dtos.BaixaTituloResponse;
import com.allstocker.finance.application.dtos.ParcelaRequest;
import com.allstocker.finance.application.dtos.TituloResponse;
import com.allstocker.finance.domain.entities.BaixaTitulo;
import com.allstocker.finance.domain.entities.Titulo;
import com.allstocker.finance.domain.enums.StatusTitulo;
import com.allstocker.finance.domain.enums.TipoTitulo;
import com.allstocker.finance.infrastructure.repositories.BaixaTituloRepository;
import com.allstocker.finance.infrastructure.repositories.TituloRepository;
import com.allstocker.purchase.domain.entities.Compra;
import com.allstocker.sales.domain.entities.Venda;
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
import java.time.LocalDate;
import java.util.Comparator;
import java.util.List;
import java.util.UUID;

@Service
@RequiredArgsConstructor
public class FinanceiroService {
    private final TituloRepository tituloRepository;
    private final BaixaTituloRepository baixaTituloRepository;
    private final CaixaService caixaService;
    private final Clock clock;

    @Transactional(propagation = Propagation.MANDATORY)
    public void gerarParcelas(Venda venda, List<ParcelaRequest> parcelas) {
        var ordenadas = parcelas.stream()
                .sorted(Comparator.comparing(ParcelaRequest::vencimento))
                .toList();

        for (int i = 0; i < ordenadas.size(); i++) {
            var p = ordenadas.get(i);
            tituloRepository.save(Titulo.aReceber(venda, i + 1, p.valor(), p.vencimento()));
        }
    }

    @Transactional(propagation = Propagation.MANDATORY)
    public void gerarTitulosCompra(
            Compra compra,
            List<ParcelaRequest> parcelas
    ) {
        var ordenadas = parcelas.stream()
                .sorted(Comparator.comparing(ParcelaRequest::vencimento))
                .toList();

        for (int i = 0; i < ordenadas.size(); i++) {
            var parcela = ordenadas.get(i);

            tituloRepository.save(
                    Titulo.aPagar(
                            compra,
                            i + 1,
                            parcela.valor(),
                            parcela.vencimento()
                    )
            );
        }
    }

    @Transactional
    public BaixaTituloResponse baixar(UUID tituloId, BaixaTituloRequest request, UUID usuarioId, boolean admin) {
        var titulo = tituloRepository.findByIdForUpdate(tituloId)
                .orElseThrow(() ->
                        new NaoEncontradoException("Título não encontrado"));

        BigDecimal juros = request.juros() == null
                ? BigDecimal.ZERO
                : request.juros();

        BigDecimal desconto = request.desconto() == null
                ? BigDecimal.ZERO
                : request.desconto();

        if (titulo.getStatus() == StatusTitulo.CANCELADO
                || titulo.getStatus() == StatusTitulo.PAGO) {
            throw new ConflitoException(
                    "Não é possível baixar um título cancelado ou pago"
            );
        }

        if (request.valor().compareTo(titulo.getSaldoAberto()) > 0) {
            throw new RegraDeNegocioException(
                    "O valor da baixa não pode ser maior que o saldo em aberto"
            );
        }

        BigDecimal valorMovimentado = request.valor()
                .add(juros)
                .subtract(desconto);

        if (valorMovimentado.signum() <= 0) {
            throw new RegraDeNegocioException(
                    "O valor movimentado precisa ser maior que zero"
            );
        }

        Caixa caixa = request.caixaId() == null
                ? null
                : caixaService.travarCaixaParaBaixa(
                request.caixaId(),
                usuarioId,
                admin
        );

        titulo.aplicarBaixa(request.valor());

        BaixaTitulo baixa = BaixaTitulo.criar(
                titulo,
                caixa,
                request.valor(),
                juros,
                desconto,
                request.forma(),
                clock.instant()
        );

        baixaTituloRepository.save(baixa);

        if (caixa != null) {
            boolean recebimento = titulo.getTipo() == TipoTitulo.RECEBER;

            caixaService.registrarBaixaTitulo(
                    caixa,
                    baixa.getId(),
                    recebimento
                            ? TipoMovimentoCaixa.RECEBIMENTO
                            : TipoMovimentoCaixa.PAGAMENTO,
                    request.forma(),
                    recebimento
                            ? valorMovimentado
                            : valorMovimentado.negate()
            );
        }

        return BaixaTituloResponse.de(baixa);
    }

    @Transactional(readOnly = true)
    public Page<TituloResponse> listarTitulos(
            TipoTitulo tipo,
            StatusTitulo status,
            Boolean vencidos,
            Pageable pageable
    ) {
        LocalDate hoje = LocalDate.now(clock);

        return tituloRepository.buscarComFiltros(
                        tipo,
                        status,
                        vencidos,
                        hoje,
                        pageable
                )
                .map(TituloResponse::de);
    }

    @Transactional(readOnly = true)
    public TituloResponse buscarTitulo(UUID id) {
        Titulo titulo = tituloRepository.findById(id)
                .orElseThrow(() ->
                        new NaoEncontradoException("Título não encontrado"));

        return TituloResponse.de(titulo);
    }
}
