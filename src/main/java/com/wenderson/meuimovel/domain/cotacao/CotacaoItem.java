
package com.wenderson.meuimovel.domain.cotacao;

import jakarta.persistence.*;
import lombok.AccessLevel;
import lombok.Getter;
import lombok.NoArgsConstructor;
import org.hibernate.annotations.Generated;
import org.hibernate.generator.EventType;

import java.math.BigDecimal;
import java.util.UUID;

@Entity
@Table(name = "fin_cotacao_item", schema = "financas")
@Getter
@NoArgsConstructor(access = AccessLevel.PROTECTED)
public class CotacaoItem {

    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    private UUID id;

    @Column(name = "familia_id", nullable = false)
    private UUID familiaId;

    @Column(name = "cotacao_id", nullable = false)
    private UUID cotacaoId;

    @Column(nullable = false, length = 200)
    private String descricao;

    @Column(length = 100)
    private String marca;

    @Column(nullable = false, length = 20)
    private String unidade;

    @Column(nullable = false, precision = 12, scale = 3)
    private BigDecimal quantidade;

    @Column(name = "valor_unitario",
            nullable = false,
            precision = 14,
            scale = 2)
    private BigDecimal valorUnitario;

    @Generated(event = {
            EventType.INSERT,
            EventType.UPDATE
    })
    @Column(precision = 14,
            scale = 2,
            insertable = false,
            updatable = false)
    private BigDecimal subtotal;

    public CotacaoItem(
            UUID familiaId,
            UUID cotacaoId,
            String descricao,
            String marca,
            String unidade,
            BigDecimal quantidade,
            BigDecimal valorUnitario
    ) {
        this.familiaId = familiaId;
        this.cotacaoId = cotacaoId;
        this.descricao = descricao.strip();
        this.marca = marca;
        this.unidade = unidade.strip();
        this.quantidade = quantidade;
        this.valorUnitario = valorUnitario;
    }

    public void atualizar(
            String descricao,
            String marca,
            String unidade,
            BigDecimal quantidade,
            BigDecimal valorUnitario
    ) {
        this.descricao = descricao.strip();
        this.marca = marca;
        this.unidade = unidade.strip();
        this.quantidade = quantidade;
        this.valorUnitario = valorUnitario;
    }
}
