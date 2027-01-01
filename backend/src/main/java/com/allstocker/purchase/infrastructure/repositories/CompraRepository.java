package com.allstocker.purchase.infrastructure.repositories;

import org.springframework.data.repository.query.Param;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.jpa.repository.Lock;
import jakarta.persistence.LockModeType;
import com.allstocker.purchase.domain.entities.Compra;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.Optional;
import java.util.UUID;

@Repository
public interface CompraRepository
        extends JpaRepository<Compra, UUID> {

    @Override
    Optional<Compra> findById(UUID id);

    @Override
    Page<Compra> findAll(Pageable pageable);

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select c from Compra c where c.id = :id")
    Optional<Compra> findByIdForUpdate(@Param("id") UUID id);
}
