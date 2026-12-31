package com.allstocker.sales.infrastructure.repositories;

import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.data.jpa.repository.EntityGraph;
import com.allstocker.sales.domain.enums.StatusVenda;
import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;
import com.allstocker.sales.domain.entities.Venda;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.UUID;

public interface VendaRepository extends JpaRepository<Venda, UUID> {

    @Query("""
            select coalesce(sum(v.total), 0) from Venda v
            where v.status = :status and v.criadoEm >= :de and v.criadoEm < :ate
            """)
    BigDecimal somarTotal(@Param("status") StatusVenda status,
                          @Param("de") Instant de, @Param("ate") Instant ate);

    long countByStatusAndCriadoEmGreaterThanEqualAndCriadoEmLessThan(
            StatusVenda status, Instant de, Instant ate);

    @EntityGraph(attributePaths = {"cliente", "usuario"})
    List<Venda> findByCriadoEmGreaterThanEqualAndCriadoEmLessThanOrderByCriadoEm(Instant de, Instant ate);
}
