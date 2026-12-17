package br.edu.ufape.hvu.sfar.solicitacao.dto;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.Size;

@JsonIgnoreProperties(ignoreUnknown = false)
public record ItemSolicitacaoCreateRequest(
        @NotNull(message = "Produto é obrigatório.")
        @Positive(message = "Produto informado é inválido.")
        Long produtoId,

        @NotNull(message = "Quantidade solicitada é obrigatória.")
        @Positive(message = "Quantidade solicitada deve ser maior que zero.")
        Integer quantidadeSolicitada,

        @Size(max = 500, message = "Observação do item deve ter no máximo 500 caracteres.")
        String observacao,

        @Positive(message = "Lote informado é inválido.")
        Long loteId,

        @Size(max = 120, message = "Número do receituário deve ter no máximo 120 caracteres.")
        String numeroReceituario
) {
    public ItemSolicitacaoCreateRequest(Long produtoId, Integer quantidadeSolicitada, String observacao) {
        this(produtoId, quantidadeSolicitada, observacao, null, null);
    }
}
