package br.edu.ufape.hvu.sfar.solicitacao.dto;

import java.math.BigDecimal;
import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.Size;

@JsonIgnoreProperties(ignoreUnknown = false)
public record ItemSolicitacaoCreateRequest(
        @NotNull(message = "Produto é obrigatório.")
        @Positive(message = "Produto informado é inválido.")
        Long produtoId,

        @NotNull(message = "Quantidade solicitada é obrigatória.")
        @DecimalMin(value = "0.001", message = "Quantidade solicitada deve ser maior que zero.")
        BigDecimal quantidadeSolicitada,

        @Size(max = 500, message = "Observação do item deve ter no máximo 500 caracteres.")
        String observacao,

        @Positive(message = "Lote informado é inválido.")
        Long loteId,

        @Size(max = 120, message = "Número do receituário deve ter no máximo 120 caracteres.")
        String numeroReceituario
) {
    public ItemSolicitacaoCreateRequest(Long produtoId, Integer quantidadeSolicitada, String observacao) {
        this(produtoId, quantidadeSolicitada != null ? BigDecimal.valueOf(quantidadeSolicitada) : null, observacao, null, null);
    }

    public ItemSolicitacaoCreateRequest(Long produtoId, Integer quantidadeSolicitada, String observacao, Long loteId, String numeroReceituario) {
        this(produtoId, quantidadeSolicitada != null ? BigDecimal.valueOf(quantidadeSolicitada) : null, observacao, loteId, numeroReceituario);
    }
}
