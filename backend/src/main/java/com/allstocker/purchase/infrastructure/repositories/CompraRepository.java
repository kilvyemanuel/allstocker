package com.allstocker.purchase.infrastructure.repositories;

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

}
