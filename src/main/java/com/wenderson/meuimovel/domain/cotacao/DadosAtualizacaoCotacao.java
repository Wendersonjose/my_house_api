
package com.wenderson.meuimovel.domain.cotacao;

import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

import java.time.LocalDate;

public record DadosAtualizacaoCotacao(

        @Size(max = 60)
        String numeroOrcamento,

        @NotNull
        LocalDate dataCotacao,

        String observacao

) {
}
