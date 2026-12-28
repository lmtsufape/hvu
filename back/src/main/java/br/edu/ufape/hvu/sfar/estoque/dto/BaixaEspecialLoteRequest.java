package br.edu.ufape.hvu.sfar.estoque.dto;

import java.math.BigDecimal;
import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import br.edu.ufape.hvu.sfar.estoque.domain.TipoBaixaEspecial;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

@JsonIgnoreProperties(ignoreUnknown = false)
public record BaixaEspecialLoteRequest(
        @NotNull(message = "Tipo de baixa é obrigatório.")
        TipoBaixaEspecial tipoBaixa,

        @NotNull(message = "Quantidade é obrigatória.")
        @DecimalMin(value = "0.001", message = "Quantidade deve ser maior que zero.")
        BigDecimal quantidade,

        @NotBlank(message = "Justificativa da baixa é obrigatória.")
        @Size(max = 255, message = "Justificativa deve ter no máximo 255 caracteres.")
        String justificativa,

        @Size(max = 2000, message = "Observação deve ter no máximo 2000 caracteres.")
        String observacao
) {
    public BaixaEspecialLoteRequest(TipoBaixaEspecial tipoBaixa, Integer quantidade, String justificativa, String observacao) {
        this(tipoBaixa, quantidade != null ? BigDecimal.valueOf(quantidade) : null, justificativa, observacao);
    }
}
