package com.allstocker.sales.domain.entities;

import com.allstocker.auth.domain.entities.Usuario;
import com.allstocker.cash.domain.entities.Caixa;
import com.allstocker.cash.domain.enums.FormaPagamento;
import com.allstocker.catalog.domain.entities.Produto;
import com.allstocker.partner.domain.entities.Cliente;
import com.allstocker.sales.domain.enums.StatusVenda;
import jakarta.persistence.*;
import jakarta.validation.constraints.Min;
import lombok.AccessLevel;
import lombok.EqualsAndHashCode;
import lombok.Getter;
import lombok.NoArgsConstructor;
import org.hibernate.annotations.BatchSize;
import org.hibernate.annotations.UuidGenerator;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

@Entity
@Table(name = "venda")
@Getter
@EqualsAndHashCode(onlyExplicitlyIncluded = true)
@NoArgsConstructor(access = AccessLevel.PROTECTED)
public class Venda {
    @Id
    @UuidGenerator(style = UuidGenerator.Style.VERSION_7)
    @EqualsAndHashCode.Include
    private UUID id;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "cliente_id")
    private Cliente cliente;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "caixa_id")
    private Caixa caixa;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "usuario_id", nullable = false)
    private Usuario usuario;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 10)
    private StatusVenda status;

    @Column(nullable = false)
    @Min(0)
    private BigDecimal desconto;

    @Column(nullable = false)
    @Min(0)
    private BigDecimal total;

    @Column(name = "criado_em", nullable = false)
    private Instant criadoEm;

    @BatchSize(size = 50)
    @OneToMany(mappedBy = "venda", cascade = CascadeType.ALL, orphanRemoval = true)
    private List<ItemVenda> itens = new ArrayList<>();

    @BatchSize(size = 50)
    @OneToMany(mappedBy = "venda", cascade = CascadeType.ALL, orphanRemoval = true)
    private List<Pagamento> pagamentos = new ArrayList<>();

    @OneToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "orcamento_id")
    private Orcamento orcamento;

    public static Venda nova(Cliente cliente, Usuario usuario, Instant agora) {
        var venda = new Venda();
        venda.cliente = cliente;
        venda.usuario = usuario;
        venda.criadoEm = agora;
        venda.status = StatusVenda.CONFIRMADA;
        venda.desconto = BigDecimal.ZERO;
        venda.total = BigDecimal.ZERO;
        return venda;
    }

    public void adicionarItem(Produto produto, BigDecimal quantidade) {
        adicionarItem(produto, quantidade, produto.getPrecoVenda());
    }

    public void adicionarItem(Produto produto, BigDecimal quantidade, BigDecimal precoUnitario) {
        itens.add(new ItemVenda(this, produto, quantidade, precoUnitario));
        total = subtotal().subtract(desconto);
    }

    public void aplicarDesconto(BigDecimal valor) {
        desconto = valor;
        total = subtotal().subtract(valor);
    }

    public void adicionarPagamento(FormaPagamento forma, BigDecimal valor) {
        pagamentos.add(new Pagamento(this, forma, valor));
    }

    public void vincularOrcamento(Orcamento orcamento) {
        this.orcamento = orcamento;
    }

    public void vincularCaixa(Caixa caixa) {
        this.caixa = caixa;
    }

    public boolean confirmada() {
        return status == StatusVenda.CONFIRMADA;
    }

    public void cancelar() {
        status = StatusVenda.CANCELADA;
    }

    public BigDecimal subtotal() {
        return itens.stream().map(ItemVenda::subtotal).reduce(BigDecimal.ZERO, BigDecimal::add);
    }
}
