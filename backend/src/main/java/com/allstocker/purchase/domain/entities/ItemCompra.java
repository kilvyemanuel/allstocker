
package com.allstocker.purchase.domain.entities;

import com.allstocker.catalog.domain.entities.Produto;
import jakarta.persistence.*;
import lombok.Getter;
import lombok.Setter;
import org.hibernate.annotations.UuidGenerator;

import java.math.BigDecimal;
import java.util.UUID;

@Entity
@Table(name = "item_compra")
@Getter
@Setter
public class ItemCompra {

    @Id
    @UuidGenerator(style = UuidGenerator.Style.VERSION_7)
    private UUID id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "compra_id", nullable = false)
    private Compra compra;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "produto_id", nullable = false)
    private Produto produto;

    @Column(name = "quantidade", nullable = false,
            precision = 12, scale = 3)
    private BigDecimal quantidade;

    @Column(name = "custo_unitario", nullable = false,
            precision = 12, scale = 4)
    private BigDecimal custoUnitario;

    public BigDecimal calcularSubtotal() {
        return quantidade.multiply(custoUnitario);
    }
}
