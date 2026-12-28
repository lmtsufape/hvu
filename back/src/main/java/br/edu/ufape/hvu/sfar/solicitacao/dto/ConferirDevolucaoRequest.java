package br.edu.ufape.hvu.sfar.solicitacao.dto;

import java.math.BigDecimal;
import java.util.List;
import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import br.edu.ufape.hvu.sfar.solicitacao.domain.DestinacaoItem;
import jakarta.validation.Valid;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.Size;

@JsonIgnoreProperties(ignoreUnknown = false)
public record ConferirDevolucaoRequest(
        @Size(max = 2000, message = "Observações do farmacêutico devem ter no máximo 2000 caracteres.")
        String observacoesFarmaceutico,

        @NotEmpty(message = "Informe ao menos um item conferido com sua destinação.")
        List<@Valid ItemConferenciaRequest> itens
) {
    @JsonIgnoreProperties(ignoreUnknown = false)
    public record ItemConferenciaRequest(
            @NotNull(message = "Item da solicitação é obrigatório.")
            @Positive(message = "Item informado é inválido.")
            Long itemSolicitacaoId,

            @NotNull(message = "Lote é obrigatório na conferência.")
            @Positive(message = "Lote informado é inválido.")
            Long loteId,

            @NotNull(message = "Destinação do item é obrigatória.")
            DestinacaoItem destinacao,

            @NotNull(message = "Quantidade conferida é obrigatória.")
            @DecimalMin(value = "0.001", message = "Quantidade conferida deve ser maior que zero.")
            BigDecimal quantidade,

            @Size(max = 120, message = "Número do receituário deve ter no máximo 120 caracteres.")
            String numeroReceituario,

            @Size(max = 500, message = "Justificativa deve ter no máximo 500 caracteres.")
            String justificativa,

            @Size(max = 1000, message = "Observação deve ter no máximo 1000 caracteres.")
            String observacao
    ) {
        public ItemConferenciaRequest(
                Long itemSolicitacaoId,
                Long loteId,
                DestinacaoItem destinacao,
                Integer quantidade,
                String numeroReceituario,
                String justificativa,
                String observacao) {
            this(itemSolicitacaoId, loteId, destinacao,
                    quantidade != null ? BigDecimal.valueOf(quantidade) : null,
                    numeroReceituario, justificativa, observacao);
        }
    }
}
