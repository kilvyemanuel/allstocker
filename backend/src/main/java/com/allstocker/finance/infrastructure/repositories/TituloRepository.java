package com.allstocker.finance.infrastructure.repositories;

import java.util.List;
import org.springframework.data.jpa.repository.Lock;
import jakarta.persistence.LockModeType;
import com.allstocker.finance.domain.entities.Titulo;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.UUID;

public interface TituloRepository extends JpaRepository<Titulo, UUID> {

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    List<Titulo> findByVendaId(UUID vendaId);

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    List<Titulo> findByCompraId(UUID compraId);
}
