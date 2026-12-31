package com.allstocker.finance.infrastructure.repositories;

import com.allstocker.finance.domain.enums.StatusTitulo;
import com.allstocker.finance.domain.enums.TipoTitulo;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.Collection;
import com.allstocker.finance.domain.entities.Titulo;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.UUID;

public interface TituloRepository extends JpaRepository<Titulo, UUID> {

    long countByTipoInAndStatusNotAndSaldoAbertoGreaterThanAndVencimentoBetween(
            Collection<TipoTitulo> tipos, StatusTitulo ignorado, BigDecimal minimo,
            LocalDate de, LocalDate ate);

    long countByTipoInAndStatusNotAndSaldoAbertoGreaterThanAndVencimentoBefore(
            Collection<TipoTitulo> tipos, StatusTitulo ignorado, BigDecimal minimo, LocalDate data);
}
