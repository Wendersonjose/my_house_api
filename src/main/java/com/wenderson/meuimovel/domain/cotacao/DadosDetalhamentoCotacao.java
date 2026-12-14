
package com.wenderson.meuimovel.domain.cotacao;

import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDate;
import java.util.List;
import java.util.UUID;

public record DadosDetalhamentoCotacao(

        UUID id,
        UUID familiaId,
        UUID manutencaoId,
        UUID fornecedorId,
        String nomeFornecedor,
        String numeroOrcamento,
        LocalDate dataCotacao,
        BigDecimal valorTotal,
        boolean selecionada,
        String observacao,
        Instant criadoEm,
        Instant atualizadoEm,
        List<DadosDetalhamentoCotacaoItem> itens

) {

    public DadosDetalhamentoCotacao(
            Cotacao cotacao,
            String nomeFornecedor,
            List<CotacaoItem> itens
    ) {

        this(
                cotacao.getId(),
                cotacao.getFamiliaId(),
                cotacao.getManutencaoId(),
                cotacao.getFornecedorId(),
                nomeFornecedor,
                cotacao.getNumeroOrcamento(),
                cotacao.getDataCotacao(),
                cotacao.getValorTotal(),
                cotacao.isSelecionada(),
                cotacao.getObservacao(),
                cotacao.getCriadoEm(),
                cotacao.getAtualizadoEm(),
                itens.stream()
                        .map(DadosDetalhamentoCotacaoItem::new)
                        .toList()
        );
    }
}
