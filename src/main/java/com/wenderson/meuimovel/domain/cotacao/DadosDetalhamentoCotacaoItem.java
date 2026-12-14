
package com.wenderson.meuimovel.domain.cotacao;

import java.math.BigDecimal;
import java.util.UUID;

public record DadosDetalhamentoCotacaoItem(

        UUID id,
        String descricao,
        String marca,
        String unidade,
        BigDecimal quantidade,
        BigDecimal valorUnitario,
        BigDecimal subtotal

) {

    public DadosDetalhamentoCotacaoItem(CotacaoItem item) {

        this(
                item.getId(),
                item.getDescricao(),
                item.getMarca(),
                item.getUnidade(),
                item.getQuantidade(),
                item.getValorUnitario(),
                item.getSubtotal()
        );
    }
}
