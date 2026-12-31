package com.allstocker.cash.infrastructure.repositories;

import com.allstocker.cash.domain.entities.Caixa;
import com.allstocker.cash.domain.enums.StatusCaixa;
import jakarta.persistence.LockModeType;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.Optional;
import java.util.UUID;

public interface CaixaRepository extends JpaRepository<Caixa, UUID> {
    boolean existsByOperadorIdAndStatus(UUID operadorId, StatusCaixa status);

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select c from Caixa c where c.id = :id")
    Optional<Caixa> findByIdForUpdate(@Param("id") UUID id);

    Page<Caixa> findByOperadorId(UUID operadorId, Pageable pageable);

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    Optional<Caixa> findByOperadorIdAndStatus(UUID operadorId, StatusCaixa status);

    // Sem bloqueio: o painel só lê, em transação somente leitura
    @Query("select c from Caixa c where c.operador.id = :operadorId and c.status = :status")
    Optional<Caixa> consultarPorOperador(@Param("operadorId") UUID operadorId, @Param("status") StatusCaixa status);
}
