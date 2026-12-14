
package com.wenderson.meuimovel.domain.cotacao;

import jakarta.persistence.*;
import lombok.AccessLevel;
import lombok.Getter;
import lombok.NoArgsConstructor;
import org.hibernate.annotations.CreationTimestamp;
import org.hibernate.annotations.UpdateTimestamp;

import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDate;
import java.util.Objects;
import java.util.UUID;

@Entity
@Table(name = "fin_cotacao", schema = "financas")
@Getter
@NoArgsConstructor(access = AccessLevel.PROTECTED)
public class Cotacao {

    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    private UUID id;

    @Column(name = "familia_id", nullable = false)
    private UUID familiaId;

    @Column(name = "manutencao_id", nullable = false)
    private UUID manutencaoId;

    @Column(name = "fornecedor_id", nullable = false)
    private UUID fornecedorId;

    @Column(name = "numero_orcamento", length = 60)
    private String numeroOrcamento;

    @Column(name = "data_cotacao", nullable = false)
    private LocalDate dataCotacao;

    @Column(name = "valor_total",
            nullable = false,
            precision = 14,
            scale = 2)
    private BigDecimal valorTotal = BigDecimal.ZERO.setScale(2);

    @Column(nullable = false)
    private boolean selecionada = false;

    @Column(columnDefinition = "TEXT")
    private String observacao;

    @CreationTimestamp
    @Column(name = "criado_em",
            nullable = false,
            updatable = false)
    private Instant criadoEm;

    @UpdateTimestamp
    @Column(name = "atualizado_em", nullable = false)
    private Instant atualizadoEm;

    public Cotacao(
            UUID familiaId,
            UUID manutencaoId,
            UUID fornecedorId,
            String numeroOrcamento,
            LocalDate dataCotacao,
            String observacao
    ) {
        this.familiaId = Objects.requireNonNull(familiaId);
        this.manutencaoId = Objects.requireNonNull(manutencaoId);
        this.fornecedorId = Objects.requireNonNull(fornecedorId);
        this.dataCotacao = Objects.requireNonNull(dataCotacao);
        this.numeroOrcamento = numeroOrcamento;
        this.observacao = observacao;
    }

    public void atualizarValorTotal(BigDecimal novoTotal) {
        Objects.requireNonNull(novoTotal);

        if (novoTotal.signum() < 0 || novoTotal.scale() > 2) {
            throw new IllegalArgumentException(
                    "Valor total inválido."
            );
        }

        if (novoTotal.compareTo(
                new BigDecimal("999999999999.99")) > 0) {
            throw new IllegalArgumentException(
                    "Valor total excede o limite permitido."
            );
        }

        this.valorTotal = novoTotal.setScale(2);
    }

    public void selecionar() {
        this.selecionada = true;
    }

    public void desmarcarSelecao() {
        this.selecionada = false;
    }

    public void atualizar(DadosAtualizacaoCotacao dados) {

        this.numeroOrcamento = dados.numeroOrcamento();
        this.dataCotacao = Objects.requireNonNull(
                dados.dataCotacao()
        );
        this.observacao = dados.observacao();
    }
}
