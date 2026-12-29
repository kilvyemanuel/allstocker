package com.allstocker.cash.infrastructure.repositories;

import com.allstocker.cash.domain.entities.MovimentoCaixa;
import com.allstocker.cash.domain.enums.FormaPagamento;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.math.BigDecimal;
import java.util.UUID;

public interface MovimentoCaixaRepository extends JpaRepository<MovimentoCaixa, UUID> {
    @Query("""
            select coalesce(sum(m.valor), 0) from MovimentoCaixa m
            where m.caixa.id = :caixaId and m.forma = :forma
            """)
    BigDecimal somarPorForma(@Param("caixaId") UUID caixaId, @Param("forma") FormaPagamento forma);
}
