package com.allstocker.catalog.infrastructure.repositories;

import com.allstocker.catalog.domain.entities.Categoria;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Optional;
import java.util.UUID;

public interface CategoriaRepository extends JpaRepository<Categoria, UUID> {
    boolean existsByNomeIgnoreCaseAndIdNot(String nome, UUID id);

    Optional<Categoria> findByNomeIgnoreCase(String nome);
    boolean existsByNomeIgnoreCase(String nome);
}
