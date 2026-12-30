package com.allstocker.finance.infrastructure.repositories;

import com.allstocker.finance.domain.entities.Titulo;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.UUID;

public interface TituloRepository extends JpaRepository<Titulo, UUID> {
}
