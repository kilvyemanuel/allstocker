package com.allstocker.finance.domain.entities;

import com.allstocker.cash.domain.entities.Caixa;
import com.allstocker.cash.domain.enums.FormaPagamento;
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
@Table(name = "baixa_titulo")
@Getter
@EqualsAndHashCode(onlyExplicitlyIncluded = true)
@NoArgsConstructor(access = AccessLevel.PROTECTED)
public class BaixaTitulo {

    @Id
    @UuidGenerator(style = UuidGenerator.Style.VERSION_7)
    @EqualsAndHashCode.Include
    private UUID id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "titulo_id", nullable = false)
    private Titulo titulo;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "caixa_id")
    private Caixa caixa;

    @Column(name = "valor", nullable = false, precision = 12, scale = 2)
    private BigDecimal valor;

    @Column(name = "juros", nullable = false, precision = 12, scale = 2)
    private BigDecimal juros;

    @Column(name = "desconto", nullable = false, precision = 12, scale = 2)
    private BigDecimal desconto;

    @Enumerated(EnumType.STRING)
    @Column(name = "forma", nullable = false, length = 8)
    private FormaPagamento forma;

    @Column(name = "criado_em", nullable = false)
    private Instant criadoEm;

    public static BaixaTitulo criar(
            Titulo titulo,
            Caixa caixa,
            BigDecimal valor,
            BigDecimal juros,
            BigDecimal desconto,
            FormaPagamento forma,
            Instant criadoEm
    ) {
        var baixa = new BaixaTitulo();
        baixa.titulo = titulo;
        baixa.caixa = caixa;
        baixa.valor = valor;
        baixa.juros = juros;
        baixa.desconto = desconto;
        baixa.forma = forma;
        baixa.criadoEm = criadoEm;
        return baixa;
    }
}