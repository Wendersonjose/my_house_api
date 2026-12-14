
package com.wenderson.meuimovel.domain.cotacao;

import jakarta.validation.constraints.*;

import java.math.BigDecimal;

public record DadosAtualizacaoCotacaoItem(

        @NotBlank
        @Size(max = 200)
        String descricao,

        @Size(max = 100)
        String marca,

        @NotBlank
        @Size(max = 20)
        String unidade,

        @NotNull
        @Positive
        @Digits(integer = 9, fraction = 3)
        BigDecimal quantidade,

        @NotNull
        @PositiveOrZero
        @Digits(integer = 12, fraction = 2)
        BigDecimal valorUnitario

) {
}
