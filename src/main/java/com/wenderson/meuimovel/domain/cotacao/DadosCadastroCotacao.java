
package com.wenderson.meuimovel.domain.cotacao;

import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

import java.time.LocalDate;
import java.util.UUID;

public record DadosCadastroCotacao(

        @NotNull
        UUID fornecedorId,

        @Size(max = 60)
        String numeroOrcamento,

        @NotNull
        LocalDate dataCotacao,

        String observacao

) {
}
