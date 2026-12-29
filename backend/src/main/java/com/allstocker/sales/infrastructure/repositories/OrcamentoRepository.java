package com.allstocker.sales.infrastructure.repositories;

import com.allstocker.sales.domain.entities.Orcamento;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.UUID;

public interface OrcamentoRepository extends JpaRepository<Orcamento, UUID> {

    Page<Orcamento> findAll(Pageable pageable);
}
