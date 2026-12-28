package br.edu.ufape.hvu.sfar.solicitacao.dto;

import java.math.BigDecimal;
import java.util.List;
import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import jakarta.validation.Valid;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;

@JsonIgnoreProperties(ignoreUnknown = false)
public record ReservarKitRequest(
        @NotEmpty(message = "Informe ao menos um item e lote para reservar.")
        List<@Valid ItemReservaRequest> reservas
) {
    @JsonIgnoreProperties(ignoreUnknown = false)
    public record ItemReservaRequest(
            @NotNull(message = "Item da solicitação é obrigatório.")
            @Positive(message = "Item da solicitação inválido.")
            Long itemSolicitacaoId,

            @NotNull(message = "Lote é obrigatório para reserva.")
            @Positive(message = "Lote informado é inválido.")
            Long loteId,

            @NotNull(message = "Quantidade reservada é obrigatória.")
            @DecimalMin(value = "0.001", message = "Quantidade reservada deve ser maior que zero.")
            BigDecimal quantidadeReservada
    ) {
        public ItemReservaRequest(Long itemSolicitacaoId, Long loteId, Integer quantidadeReservada) {
            this(itemSolicitacaoId, loteId,
                    quantidadeReservada != null ? BigDecimal.valueOf(quantidadeReservada) : null);
        }
    }
}
