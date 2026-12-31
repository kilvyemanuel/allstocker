package com.allstocker.catalog.infrastructure.repositories;

import com.allstocker.catalog.domain.entities.Produto;
import jakarta.persistence.LockModeType;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.math.BigDecimal;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface ProdutoRepository extends JpaRepository<Produto, UUID> {
    Optional<Produto> findBySku(String sku);
    boolean existsBySku(String sku);
    Optional<Produto> findByCodigoBarras(String codigoBarras);
    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("SELECT p FROM Produto p WHERE p.id = :id")
    Optional<Produto> findByIdForUpdate(@Param("id") UUID id);
    List<Produto> findByAtivoTrueAndSaldoLessThanEqual(BigDecimal saldo);

    @EntityGraph(attributePaths = "categoria")
    Page<Produto> findByCategoriaIdAndNomeContainingIgnoreCase(UUID categoriaId, String nome, Pageable pageable);

    @EntityGraph(attributePaths = "categoria")
    Page<Produto> findByNomeContainingIgnoreCase(String nome, Pageable pageable);

    @EntityGraph(attributePaths = "categoria")
    Page<Produto> findByCategoriaId(UUID categoriaId, Pageable pageable);

    @Override
    @EntityGraph(attributePaths = "categoria")
    Page<Produto> findAll(Pageable pageable);

    @Query("select count(p) from Produto p where p.ativo = true and p.saldo < p.estoqueMinimo")
    long contarEstoqueBaixo();
}
