package com.allstocker.report.application.services;

import com.allstocker.auth.domain.enums.Perfil;
import com.allstocker.cash.domain.enums.FormaPagamento;
import com.allstocker.cash.domain.enums.StatusCaixa;
import com.allstocker.cash.infrastructure.repositories.CaixaRepository;
import com.allstocker.cash.infrastructure.repositories.MovimentoCaixaRepository;
import com.allstocker.catalog.infrastructure.repositories.ProdutoRepository;
import com.allstocker.finance.domain.enums.StatusTitulo;
import com.allstocker.finance.domain.enums.TipoTitulo;
import com.allstocker.finance.infrastructure.repositories.TituloRepository;
import com.allstocker.report.application.dtos.PainelResponse;
import com.allstocker.sales.domain.entities.Venda;
import com.allstocker.sales.domain.enums.StatusVenda;
import com.allstocker.sales.infrastructure.repositories.VendaRepository;
import com.allstocker.shared.exception.RegraDeNegocioException;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.nio.charset.StandardCharsets;
import java.time.Clock;
import java.time.Instant;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.util.EnumSet;
import java.util.Set;
import java.util.UUID;

@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class PainelService {
    private static final int DIAS_A_VENCER = 7;
    private static final DateTimeFormatter DATA_HORA = DateTimeFormatter.ofPattern("dd/MM/yyyy HH:mm");

    private final VendaRepository vendaRepository;
    private final TituloRepository tituloRepository;
    private final ProdutoRepository produtoRepository;
    private final CaixaRepository caixaRepository;
    private final MovimentoCaixaRepository movimentoCaixaRepository;
    private final Clock clock;

    public PainelResponse montarPainel(UUID usuarioId, Perfil perfil) {
        var hoje = LocalDate.now(clock);

        BigDecimal vendasDoDia = null;
        Long qtdVendas = null;
        if (EnumSet.of(Perfil.ADMIN, Perfil.VENDEDOR, Perfil.CAIXA).contains(perfil)) {
            var de = inicioDoDia(hoje);
            var ate = inicioDoDia(hoje.plusDays(1));
            vendasDoDia = vendaRepository.somarTotal(StatusVenda.CONFIRMADA, de, ate);
            qtdVendas = vendaRepository.countByStatusAndCriadoEmGreaterThanEqualAndCriadoEmLessThan(
                    StatusVenda.CONFIRMADA, de, ate);
        }

        Boolean caixaAberto = null;
        BigDecimal saldoCaixa = null;
        if (perfil == Perfil.ADMIN || perfil == Perfil.CAIXA) {
            var caixa = caixaRepository.consultarPorOperador(usuarioId, StatusCaixa.ABERTO);
            caixaAberto = caixa.isPresent();
            saldoCaixa = caixa
                    .map(c -> c.getSaldoInicial().add(
                            movimentoCaixaRepository.somarPorForma(c.getId(), FormaPagamento.DINHEIRO)))
                    .orElse(null);
        }

        Long vencendo = null;
        Long vencidos = null;
        var tipos = titulosVisiveis(perfil);
        if (!tipos.isEmpty()) {
            vencendo = tituloRepository
                    .countByTipoInAndStatusNotAndSaldoAbertoGreaterThanAndVencimentoBetween(
                            tipos, StatusTitulo.CANCELADO, BigDecimal.ZERO,
                            hoje, hoje.plusDays(DIAS_A_VENCER));
            vencidos = tituloRepository
                    .countByTipoInAndStatusNotAndSaldoAbertoGreaterThanAndVencimentoBefore(
                            tipos, StatusTitulo.CANCELADO, BigDecimal.ZERO, hoje);
        }

        Long estoqueBaixo = perfil == Perfil.ADMIN || perfil == Perfil.ESTOQUISTA
                ? produtoRepository.contarEstoqueBaixo() : null;

        return new PainelResponse(vendasDoDia, qtdVendas, caixaAberto, saldoCaixa,
                vencendo, vencidos, estoqueBaixo);
    }

    public byte[] exportarVendasCsv(LocalDate de, LocalDate ate) {
        if (ate.isBefore(de))
            throw new RegraDeNegocioException("A data final não pode ser anterior à inicial");

        // BOM para o Excel reconhecer o UTF-8
        var csv = new StringBuilder("\uFEFFData;Cliente;Vendedor;Desconto;Total;Status\r\n");

        vendaRepository.findByCriadoEmGreaterThanEqualAndCriadoEmLessThanOrderByCriadoEm(
                        inicioDoDia(de), inicioDoDia(ate.plusDays(1)))
                .forEach(v -> csv.append(linha(v)));

        return csv.toString().getBytes(StandardCharsets.UTF_8);
    }

    private String linha(Venda v) {
        return String.join(";",
                DATA_HORA.format(v.getCriadoEm().atZone(clock.getZone())),
                texto(v.getCliente() == null ? "" : v.getCliente().getNome()),
                texto(v.getUsuario().getNome()),
                numero(v.getDesconto()),
                numero(v.getTotal()),
                v.getStatus().name()) + "\r\n";
    }

    private static String numero(BigDecimal valor) {
        return valor.toPlainString().replace('.', ',');
    }

    private static String texto(String valor) {
        // Impede que o Excel execute o valor como fórmula
        if (!valor.isEmpty() && "=+-@\t\r".indexOf(valor.charAt(0)) >= 0)
            valor = "'" + valor;

        if (valor.matches("(?s).*[;\"\r\n].*"))
            valor = "\"" + valor.replace("\"", "\"\"") + "\"";

        return valor;
    }

    private static Set<TipoTitulo> titulosVisiveis(Perfil perfil) {
        return switch (perfil) {
            case ADMIN, FINANCEIRO -> EnumSet.allOf(TipoTitulo.class);
            case CAIXA -> EnumSet.of(TipoTitulo.RECEBER);
            case VENDEDOR, ESTOQUISTA -> EnumSet.noneOf(TipoTitulo.class);
        };
    }

    private Instant inicioDoDia(LocalDate data) {
        return data.atStartOfDay(clock.getZone()).toInstant();
    }
}
