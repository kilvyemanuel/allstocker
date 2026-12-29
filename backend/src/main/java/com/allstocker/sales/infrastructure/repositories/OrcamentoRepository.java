package com.allstocker.sales.infrastructure.repositories;

import com.allstocker.sales.domain.entities.Orcamento;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import jakarta.persistence.LockModeType;
import java.util.Optional;

import java.util.UUID;

public interface OrcamentoRepository extends JpaRepository<Orcamento, UUID> {
    Page<Orcamento> findAll(Pageable pageable);

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select o from Orcamento o where o.id = :id")
    Optional<Orcamento> findByIdForUpdate(@Param("id") UUID id);
}
