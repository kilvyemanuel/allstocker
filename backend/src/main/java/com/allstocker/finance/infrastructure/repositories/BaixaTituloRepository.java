package com.allstocker.finance.infrastructure.repositories;

import com.allstocker.finance.domain.entities.BaixaTitulo;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.UUID;

public interface BaixaTituloRepository
        extends JpaRepository<BaixaTitulo, UUID> {
}