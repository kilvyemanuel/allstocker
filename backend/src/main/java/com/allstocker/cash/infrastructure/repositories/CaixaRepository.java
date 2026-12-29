package com.allstocker.cash.infrastructure.repositories;

import com.allstocker.cash.domain.entities.Caixa;
import com.allstocker.cash.domain.enums.StatusCaixa;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.UUID;

public interface CaixaRepository extends JpaRepository<Caixa, UUID> {
    boolean existsByOperadorIdAndStatus(UUID operadorId, StatusCaixa status);
}
