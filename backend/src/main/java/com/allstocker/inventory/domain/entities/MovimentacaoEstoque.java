package com.allstocker.inventory.domain.entities;

import com.allstocker.auth.domain.entities.Usuario;
import com.allstocker.catalog.domain.entities.Produto;
import com.allstocker.inventory.domain.valueobjects.Origem;
import com.allstocker.inventory.domain.enums.TipoMovimentacao;
import jakarta.persistence.*;
import jakarta.validation.constraints.Min;
import lombok.AccessLevel;
import lombok.EqualsAndHashCode;
import lombok.Getter;
import lombok.NoArgsConstructor;
import org.hibernate.annotations.CreationTimestamp;
import org.hibernate.annotations.UuidGenerator;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.UUID;

@Entity
@Table(name = "movimentacao_estoque")
@Getter
@EqualsAndHashCode(onlyExplicitlyIncluded = true)
@NoArgsConstructor(access = AccessLevel.PROTECTED)
public class MovimentacaoEstoque {
    @Id
    @UuidGenerator(style = UuidGenerator.Style.VERSION_7)
    @EqualsAndHashCode.Include
    private UUID id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "produto_id", nullable = false)
    private Produto produto;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 10)
    private TipoMovimentacao tipo;

    @Column(nullable = false)
    private BigDecimal quantidade;

    @Column(name = "saldo_resultante", nullable = false)
    @Min(0)
    private BigDecimal saldoResultante;

    @Column(name = "origem_tipo", length = 30, nullable = false)
    private String origemTipo;

    @Column(name = "origem_id")
    private UUID origemId;

    private String motivo;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "usuario_id", nullable = false)
    private Usuario usuario;

    @CreationTimestamp
    @Column(name = "criado_em", nullable = false)
    private Instant criadoEm;

    public static MovimentacaoEstoque criar(Produto produto, Origem origem, BigDecimal quantidade,
                                            BigDecimal novoSaldo, Usuario usuario) {
        var movimentacaoEstoque = new MovimentacaoEstoque();
        movimentacaoEstoque.produto = produto;
        movimentacaoEstoque.tipo = tipoDe(origem.tipo(), quantidade);
        movimentacaoEstoque.quantidade = quantidade;
        movimentacaoEstoque.saldoResultante = novoSaldo;
        movimentacaoEstoque.origemTipo = origem.tipo();
        movimentacaoEstoque.origemId = origem.id();
        movimentacaoEstoque.motivo = origem.motivo();
        movimentacaoEstoque.usuario = usuario;
        return movimentacaoEstoque;
    }

    private static TipoMovimentacao tipoDe(String origem, BigDecimal quantidade) {
        boolean entrada = quantidade.signum() > 0;
        if (origem.equals("AJUSTE")) return TipoMovimentacao.AJUSTE;
        if (origem.equals("VENDA") && entrada) return TipoMovimentacao.ESTORNO;
        if (origem.equals("COMPRA") && !entrada) return TipoMovimentacao.ESTORNO;
        return entrada ? TipoMovimentacao.ENTRADA : TipoMovimentacao.SAIDA;
    }
}
