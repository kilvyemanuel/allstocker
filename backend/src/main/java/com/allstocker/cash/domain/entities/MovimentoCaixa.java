package com.allstocker.cash.domain.entities;

import com.allstocker.cash.domain.enums.FormaPagamento;
import com.allstocker.cash.domain.enums.TipoMovimentoCaixa;
import jakarta.persistence.*;
import lombok.AccessLevel;
import lombok.EqualsAndHashCode;
import lombok.Getter;
import lombok.NoArgsConstructor;
import org.hibernate.annotations.UuidGenerator;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.UUID;

@Entity
@Table(name = "movimento_caixa")
@Getter
@EqualsAndHashCode(onlyExplicitlyIncluded = true)
@NoArgsConstructor(access = AccessLevel.PROTECTED)
public class MovimentoCaixa {
    @Id
    @UuidGenerator(style = UuidGenerator.Style.VERSION_7)
    @EqualsAndHashCode.Include
    private UUID id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "caixa_id", nullable = false)
    private Caixa caixa;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    private TipoMovimentoCaixa tipo;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 10)
    private FormaPagamento forma;

    // Positivo entra no caixa, negativo sai
    @Column(nullable = false)
    private BigDecimal valor;

    @Column(name = "origem_tipo")
    private String origemTipo;

    @Column(name = "origem_id")
    private UUID origemId;

    @Column(name = "criado_em", nullable = false)
    private Instant criadoEm;

    public static MovimentoCaixa emDinheiro(Caixa caixa, TipoMovimentoCaixa tipo,
                                            BigDecimal valor, Instant agora) {
        var movimento = new MovimentoCaixa();
        movimento.caixa = caixa;
        movimento.tipo = tipo;
        movimento.forma = FormaPagamento.DINHEIRO;
        movimento.valor = valor;
        movimento.criadoEm = agora;
        return movimento;
    }

    public static MovimentoCaixa daVenda(Caixa caixa, UUID vendaId, FormaPagamento forma,
                                         BigDecimal valor, Instant agora) {
        var movimento = emDinheiro(caixa, TipoMovimentoCaixa.VENDA, valor, agora);
        movimento.forma = forma;
        movimento.origemTipo = "VENDA";
        movimento.origemId = vendaId;
        return movimento;
    }

    public static MovimentoCaixa daBaixaTitulo(
            Caixa caixa,
            UUID baixaTituloId,
            TipoMovimentoCaixa tipo,
            FormaPagamento forma,
            BigDecimal valor,
            Instant agora
    ) {
        var movimento = emDinheiro(caixa, tipo, valor, agora);
        movimento.forma = forma;
        movimento.origemTipo = "BAIXA_TITULO";
        movimento.origemId = baixaTituloId;
        return movimento;
    }
}
