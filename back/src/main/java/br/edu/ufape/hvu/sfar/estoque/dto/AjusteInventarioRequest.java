package br.edu.ufape.hvu.sfar.estoque.dto;

import java.math.BigDecimal;
import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

@JsonIgnoreProperties(ignoreUnknown = false)
public record AjusteInventarioRequest(
        @NotNull(message = "Novo saldo é obrigatório.")
        @Min(value = 0, message = "Novo saldo não pode ser negativo.")
        Integer novoSaldo,

        @NotBlank(message = "Justificativa do ajuste de inventário é obrigatória.")
        @Size(max = 255, message = "Justificativa deve ter no máximo 255 caracteres.")
        String justificativa,

        @Size(max = 2000, message = "Observação deve ter no máximo 2000 caracteres.")
        String observacao,

        @DecimalMin(value = "0.000", inclusive = true, message = "Saldo do frasco aberto não pode ser negativo.")
        BigDecimal novoConteudoAberto,

        @DecimalMin(value = "0.001", message = "Conteúdo por frasco/unidade deve ser maior que zero.")
        BigDecimal novoConteudoPorUnidade
) {
    public AjusteInventarioRequest(Integer novoSaldo, String justificativa, String observacao) {
        this(novoSaldo, justificativa, observacao, null, null);
    }
}
