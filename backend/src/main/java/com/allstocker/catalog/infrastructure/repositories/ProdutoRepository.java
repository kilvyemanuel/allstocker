    package com.allstocker.catalog.infrastructure.repositories;

    import com.allstocker.catalog.domain.entities.Produto;
    import org.springframework.data.jpa.repository.JpaRepository;

    import java.util.UUID;

    public interface ProdutoRepository extends JpaRepository<Produto, UUID> {
        boolean existsBySku(String sku);
        boolean existsByCodigoBarras(String codigoBarras);
        boolean existsBySkuAndIdNot(String sku, UUID id);
        boolean existsByCodigoBarrasAndIdNot(String codigoBarras, UUID id);
    }