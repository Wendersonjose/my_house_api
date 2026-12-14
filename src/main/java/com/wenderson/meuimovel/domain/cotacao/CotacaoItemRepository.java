
package com.wenderson.meuimovel.domain.cotacao;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.math.BigDecimal;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface CotacaoItemRepository
        extends JpaRepository<CotacaoItem, UUID> {

    Optional<CotacaoItem> findByIdAndFamiliaIdAndCotacaoId(
            UUID id,
            UUID familiaId,
            UUID cotacaoId
    );

    List<CotacaoItem> findAllByFamiliaIdAndCotacaoId(
            UUID familiaId,
            UUID cotacaoId
    );

    boolean existsByFamiliaIdAndCotacaoId(
            UUID familiaId,
            UUID cotacaoId
    );

    @Query("""
            SELECT COALESCE(SUM(i.subtotal), 0)
            FROM CotacaoItem i
            WHERE i.familiaId = :familiaId
              AND i.cotacaoId = :cotacaoId
            """)
    BigDecimal calcularValorTotal(
            @Param("familiaId") UUID familiaId,
            @Param("cotacaoId") UUID cotacaoId
    );
}
