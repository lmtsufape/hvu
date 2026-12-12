package br.edu.ufape.hvu.sfar.solicitacao.dto;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.Size;

@JsonIgnoreProperties(ignoreUnknown = false)
public record DispensarItemRequest(
        @NotNull(message = "Item da solicitação é obrigatório.")
        @Positive(message = "Item da solicitação informado é inválido.")
        Long itemSolicitacaoId,

        @NotNull(message = "Lote é obrigatório para dispensação.")
        @Positive(message = "Lote informado é inválido.")
        Long loteId,

        @NotNull(message = "Quantidade dispensada é obrigatória.")
        @Positive(message = "Quantidade dispensada deve ser maior que zero.")
        Integer quantidadeDispensada,

        @Size(max = 120, message = "Número do receituário deve ter no máximo 120 caracteres.")
        String numeroReceituario
) {
}
