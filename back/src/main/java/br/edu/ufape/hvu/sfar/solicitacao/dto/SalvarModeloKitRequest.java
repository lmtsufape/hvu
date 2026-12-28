package br.edu.ufape.hvu.sfar.solicitacao.dto;

import java.math.BigDecimal;
import java.util.List;
import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import jakarta.validation.Valid;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.Size;

@JsonIgnoreProperties(ignoreUnknown = false)
public record SalvarModeloKitRequest(
        @NotBlank(message = "Informe o nome do modelo de kit.")
        @Size(max = 160, message = "Nome do modelo deve ter no máximo 160 caracteres.")
        String nome,

        @Size(max = 500, message = "Descrição deve ter no máximo 500 caracteres.")
        String descricao,

        Boolean ativo,

        @NotEmpty(message = "Informe ao menos um produto no modelo de kit.")
        List<@Valid ItemModeloKitRequest> itens
) {
    @JsonIgnoreProperties(ignoreUnknown = false)
    public record ItemModeloKitRequest(
            @NotNull(message = "Produto é obrigatório.")
            @Positive(message = "Produto informado é inválido.")
            Long produtoId,

            @NotNull(message = "Quantidade padrão é obrigatória.")
            @DecimalMin(value = "0.001", message = "Quantidade padrão deve ser maior que zero.")
            BigDecimal quantidadePadrao,

            @Size(max = 300, message = "Observação deve ter no máximo 300 caracteres.")
            String observacao
    ) {
        public ItemModeloKitRequest(Long produtoId, Integer quantidadePadrao, String observacao) {
            this(produtoId, quantidadePadrao != null ? BigDecimal.valueOf(quantidadePadrao) : null, observacao);
        }
    }
}
