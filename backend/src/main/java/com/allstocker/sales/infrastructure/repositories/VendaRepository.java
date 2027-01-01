
package com.allstocker.sales.infrastructure.repositories;

import com.allstocker.sales.domain.entities.Venda;
import com.allstocker.sales.domain.enums.StatusVenda;
import jakarta.persistence.LockModeType;
import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface VendaRepository extends JpaRepository<Venda, UUID> {

    @Query("""
            select coalesce(sum(v.total), 0) from Venda v
            where v.status = :status and v.criadoEm >= :de and v.criadoEm < :ate
            """)
    BigDecimal somarTotal(
            @Param("status") StatusVenda status,
            @Param("de") Instant de,
            @Param("ate") Instant ate);

    long countByStatusAndCriadoEmGreaterThanEqualAndCriadoEmLessThan(
            StatusVenda status, Instant de, Instant ate);

    @EntityGraph(attributePaths = {"cliente", "usuario"})
    List<Venda> findByCriadoEmGreaterThanEqualAndCriadoEmLessThanOrderByCriadoEm(
            Instant de, Instant ate);

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select v from Venda v where v.id = :id")
    Optional<Venda> findByIdForUpdate(@Param("id") UUID id);
}

