package com.wenderson.meuimovel.domain.cotacao;

import jakarta.persistence.LockModeType;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface CotacaoRepository
        extends JpaRepository<Cotacao, UUID> {

    Optional<Cotacao> findByIdAndFamiliaId(
            UUID id,
            UUID familiaId
    );

    List<Cotacao> findAllByFamiliaIdAndManutencaoIdOrderByDataCotacaoDesc(
            UUID familiaId,
            UUID manutencaoId
    );

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("""
            SELECT c FROM Cotacao c
            WHERE c.id = :id
              AND c.familiaId = :familiaId
            """)
    Optional<Cotacao> buscarParaAtualizacao(
            @Param("id") UUID id,
            @Param("familiaId") UUID familiaId
    );
}