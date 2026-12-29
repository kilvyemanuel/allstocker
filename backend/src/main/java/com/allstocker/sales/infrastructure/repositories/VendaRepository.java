package com.allstocker.sales.infrastructure.repositories;

import com.allstocker.sales.domain.entities.Venda;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.UUID;

public interface VendaRepository extends JpaRepository<Venda, UUID> {
}
