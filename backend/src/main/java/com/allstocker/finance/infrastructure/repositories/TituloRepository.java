
package com.allstocker.finance.infrastructure.repositories;

import com.allstocker.finance.domain.entities.Titulo;
import com.allstocker.finance.domain.enums.StatusTitulo;
import com.allstocker.finance.domain.enums.TipoTitulo;
import jakarta.persistence.LockModeType;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.Collection;
import java.util.List;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;

public interface TituloRepository extends JpaRepository<Titulo, UUID> {

    long countByTipoInAndStatusNotAndSaldoAbertoGreaterThanAndVencimentoBetween(
            Collection<TipoTitulo> tipos,
            StatusTitulo ignorado,
            BigDecimal minimo,
            LocalDate de,
            LocalDate ate);

    long countByTipoInAndStatusNotAndSaldoAbertoGreaterThanAndVencimentoBefore(
            Collection<TipoTitulo> tipos,
            StatusTitulo ignorado,
            BigDecimal minimo,
            LocalDate data);

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    List<Titulo> findByVendaId(UUID vendaId);

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    List<Titulo> findByCompraId(UUID compraId);
}
