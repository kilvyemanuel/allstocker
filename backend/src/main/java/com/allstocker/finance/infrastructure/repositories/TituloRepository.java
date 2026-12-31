package com.allstocker.finance.infrastructure.repositories;

import com.allstocker.finance.domain.entities.Titulo;
import com.allstocker.finance.domain.enums.StatusTitulo;
import com.allstocker.finance.domain.enums.TipoTitulo;
import jakarta.persistence.LockModeType;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.time.LocalDate;
import java.util.Optional;
import java.util.UUID;

public interface TituloRepository extends JpaRepository<Titulo, UUID> {
    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select t from Titulo t where t.id = :id")
    Optional<Titulo> findByIdForUpdate(@Param("id") UUID id);

    @Query("""
        select t
        from Titulo t
        where (:tipo is null or t.tipo = :tipo)
          and (:status is null or t.status = :status)
          and (
                :vencidos is null
                or :vencidos = false
                or (t.vencimento < :hoje and t.saldoAberto > 0)
          )
        """)
    Page<Titulo> buscarComFiltros(
            @Param("tipo") TipoTitulo tipo,
            @Param("status") StatusTitulo status,
            @Param("vencidos") Boolean vencidos,
            @Param("hoje") LocalDate hoje,
            Pageable pageable
    );
}
