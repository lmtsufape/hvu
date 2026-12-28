package br.edu.ufape.hvu.sfar.solicitacao.dto;

import java.math.BigDecimal;
import java.util.List;
import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import jakarta.validation.Valid;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.Size;

@JsonIgnoreProperties(ignoreUnknown = false)
public record RegistrarDevolucaoMedicoRequest(
        @Size(max = 40, message = "Tipo de devolução inválido.")
        String tipoDevolucao,

        @NotBlank(message = "Informe o motivo da devolução.")
        @Size(max = 500, message = "Motivo da devolução deve ter no máximo 500 caracteres.")
        String motivoDevolucao,

        @Size(max = 2000, message = "Observações da devolução devem ter no máximo 2000 caracteres.")
        String observacoesDevolucao,

        List<@Valid ItemDevolucaoMedicoRequest> itens
) {
    @JsonIgnoreProperties(ignoreUnknown = false)
    public record ItemDevolucaoMedicoRequest(
            @NotNull(message = "Item da solicitação é obrigatório.")
            @Positive(message = "Item informado é inválido.")
            Long itemSolicitacaoId,

            @NotNull(message = "Lote é obrigatório na devolução.")
            @Positive(message = "Lote informado é inválido.")
            Long loteId,

            @NotNull(message = "Quantidade devolvida é obrigatória.")
            @DecimalMin(value = "0.001", message = "Quantidade devolvida deve ser maior que zero.")
            BigDecimal quantidadeInformada,

            @Size(max = 500, message = "Observação do item deve ter no máximo 500 caracteres.")
            String observacao
    ) {
        public ItemDevolucaoMedicoRequest(
                Long itemSolicitacaoId,
                Long loteId,
                Integer quantidadeInformada,
                String observacao) {
            this(itemSolicitacaoId, loteId,
                    quantidadeInformada != null ? BigDecimal.valueOf(quantidadeInformada) : null,
                    observacao);
        }
    }
}
