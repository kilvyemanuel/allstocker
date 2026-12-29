package com.allstocker.sales.domain.entities;

import com.allstocker.cash.domain.enums.FormaPagamento;
import jakarta.persistence.*;
import lombok.AccessLevel;
import lombok.EqualsAndHashCode;
import lombok.Getter;
import lombok.NoArgsConstructor;
import org.hibernate.annotations.UuidGenerator;

import java.math.BigDecimal;
import java.util.UUID;

@Entity
@Table(name = "pagamento")
@Getter
@EqualsAndHashCode(onlyExplicitlyIncluded = true)
@NoArgsConstructor(access = AccessLevel.PROTECTED)
public class Pagamento {
    @Id
    @UuidGenerator(style = UuidGenerator.Style.VERSION_7)
    @EqualsAndHashCode.Include
    private UUID id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "venda_id", nullable = false)
    private Venda venda;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 8)
    private FormaPagamento forma;

    @Column(nullable = false)
    private BigDecimal valor;

    Pagamento(Venda venda, FormaPagamento forma, BigDecimal valor) {
        this.venda = venda;
        this.forma = forma;
        this.valor = valor;
    }
}
