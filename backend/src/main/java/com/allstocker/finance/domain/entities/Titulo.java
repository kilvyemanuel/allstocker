package com.allstocker.finance.domain.entities;

import com.allstocker.finance.domain.enums.StatusTitulo;
import com.allstocker.finance.domain.enums.TipoTitulo;
import com.allstocker.partner.domain.entities.Cliente;
import com.allstocker.partner.domain.entities.Fornecedor;
import com.allstocker.purchase.domain.entities.Compra;
import com.allstocker.sales.domain.entities.Venda;
import com.allstocker.shared.exception.ConflitoException;
import com.allstocker.shared.exception.RegraDeNegocioException;
import jakarta.persistence.*;
import lombok.AccessLevel;
import lombok.EqualsAndHashCode;
import lombok.Getter;
import lombok.NoArgsConstructor;
import org.hibernate.annotations.UuidGenerator;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.UUID;

@Entity
@Table(name = "titulo")
@Getter
@EqualsAndHashCode(onlyExplicitlyIncluded = true)
@NoArgsConstructor(access = AccessLevel.PROTECTED)
public class Titulo {
    @Id
    @UuidGenerator(style = UuidGenerator.Style.VERSION_7)
    @EqualsAndHashCode.Include
    private UUID id;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 7)
    private TipoTitulo tipo;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "cliente_id")
    private Cliente cliente;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "compra_id")
    private Compra compra;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "venda_id")
    private Venda venda;

    @Column(nullable = false)
    private int parcela;

    @Column(nullable = false)
    private BigDecimal valor;

    @Column(name = "saldo_aberto", nullable = false)
    private BigDecimal saldoAberto;

    @Column(nullable = false)
    private LocalDate vencimento;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 9)
    private StatusTitulo status;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "fornecedor_id")
    private Fornecedor fornecedor;

    public static Titulo aReceber(Venda venda, int parcela, BigDecimal valor, LocalDate vencimento) {
        var titulo = new Titulo();
        titulo.tipo = TipoTitulo.RECEBER;
        titulo.cliente = venda.getCliente();
        titulo.venda = venda;
        titulo.parcela = parcela;
        titulo.valor = valor;
        titulo.saldoAberto = valor;
        titulo.vencimento = vencimento;
        titulo.status = StatusTitulo.ABERTO;
        return titulo;
    }

    public static Titulo aPagar(
            Compra compra,
            int parcela,
            BigDecimal valor,
            LocalDate vencimento
    ) {
        var titulo = new Titulo();
        titulo.tipo = TipoTitulo.PAGAR;
        titulo.fornecedor = compra.getFornecedor();
        titulo.compra = compra;
        titulo.parcela = parcela;
        titulo.valor = valor;
        titulo.saldoAberto = valor;
        titulo.vencimento = vencimento;
        titulo.status = StatusTitulo.ABERTO;
        return titulo;
    }

    public void aplicarBaixa(BigDecimal valor) {
        if (status == StatusTitulo.CANCELADO || status == StatusTitulo.PAGO) {
            throw new ConflitoException(
                    "Não é possível baixar um título cancelado ou pago"
            );
        }

        if (valor == null || valor.signum() <= 0) {
            throw new RegraDeNegocioException(
                    "O valor da baixa deve ser maior que zero"
            );
        }

        if (valor.compareTo(saldoAberto) > 0) {
            throw new RegraDeNegocioException(
                    "O valor da baixa não pode ser maior que o saldo em aberto"
            );
        }

        saldoAberto = saldoAberto.subtract(valor);
        status = saldoAberto.signum() == 0
                ? StatusTitulo.PAGO
                : StatusTitulo.PARCIAL;
    }
}
