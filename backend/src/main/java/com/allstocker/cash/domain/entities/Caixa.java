package com.allstocker.cash.domain.entities;

import com.allstocker.auth.domain.entities.Usuario;
import com.allstocker.cash.domain.enums.StatusCaixa;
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
@Table(name = "caixa")
@Getter
@EqualsAndHashCode(onlyExplicitlyIncluded = true)
@NoArgsConstructor(access = AccessLevel.PROTECTED)
public class Caixa {
    @Id
    @UuidGenerator(style = UuidGenerator.Style.VERSION_7)
    @EqualsAndHashCode.Include
    private UUID id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "operador_id", nullable = false)
    private Usuario operador;

    @Column(name = "aberto_em", nullable = false)
    private Instant abertoEm;

    @Column(name = "saldo_inicial", nullable = false)
    private BigDecimal saldoInicial;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 10)
    private StatusCaixa status;

    public static Caixa abrir(Usuario operador, BigDecimal saldoInicial, Instant agora) {
        var caixa = new Caixa();
        caixa.operador = operador;
        caixa.saldoInicial = saldoInicial;
        caixa.abertoEm = agora;
        caixa.status = StatusCaixa.ABERTO;
        return caixa;
    }

    public boolean aberto() {
        return status == StatusCaixa.ABERTO;
    }
}
