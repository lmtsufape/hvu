package br.edu.ufape.hvu.sfar.estoque.dto;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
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
        String observacao
) {
}
