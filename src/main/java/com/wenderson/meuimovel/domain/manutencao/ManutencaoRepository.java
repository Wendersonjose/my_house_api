package com.wenderson.meuimovel.domain.manutencao;

import org.springframework.data.jpa.repository.JpaRepository;
import jakarta.persistence.LockModeType;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface ManutencaoRepository
        extends JpaRepository<Manutencao, UUID> {

    List<Manutencao> findAllByFamiliaIdOrderByCriadoEmDesc(
            UUID familiaId
    );

    Optional<Manutencao> findByIdAndFamiliaId(
            UUID id,
            UUID familiaId
    );

    List<Manutencao> findAllByFamiliaIdAndImovelIdOrderByCriadoEmDesc(
            UUID familiaId,
            Long imovelId
    );

    List<Manutencao> findAllByFamiliaIdAndStatusOrderByCriadoEmDesc(
            UUID familiaId,
            StatusManutencao status
    );

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("""
        SELECT m FROM Manutencao m
        WHERE m.id = :id
          AND m.familiaId = :familiaId
        """)
    Optional<Manutencao> buscarParaAtualizacao(
            @Param("id") UUID id,
            @Param("familiaId") UUID familiaId
    );
}