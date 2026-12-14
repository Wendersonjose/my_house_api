
package com.wenderson.meuimovel.domain.cotacao;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.UUID;

public record DadosListagemCotacao(

        UUID id,
        UUID manutencaoId,
        UUID fornecedorId,
        String nomeFornecedor,
        String numeroOrcamento,
        LocalDate dataCotacao,
        BigDecimal valorTotal,
        boolean selecionada

) {

    public DadosListagemCotacao(
            Cotacao cotacao,
            String nomeFornecedor
    ) {

        this(
                cotacao.getId(),
                cotacao.getManutencaoId(),
                cotacao.getFornecedorId(),
                nomeFornecedor,
                cotacao.getNumeroOrcamento(),
                cotacao.getDataCotacao(),
                cotacao.getValorTotal(),
                cotacao.isSelecionada()
        );
    }
}
