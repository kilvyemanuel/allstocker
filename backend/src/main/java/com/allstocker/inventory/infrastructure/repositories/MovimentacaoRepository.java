package com.allstocker.inventory.infrastructure.repositories;

import com.allstocker.inventory.domain.entities.MovimentacaoEstoque;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.UUID;

public interface MovimentacaoRepository extends JpaRepository<MovimentacaoEstoque, UUID> {
}
