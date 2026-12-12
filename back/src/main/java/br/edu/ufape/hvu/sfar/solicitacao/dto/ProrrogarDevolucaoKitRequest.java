package br.edu.ufape.hvu.sfar.solicitacao.dto;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

@JsonIgnoreProperties(ignoreUnknown = false)
public record ProrrogarDevolucaoKitRequest(
        @NotBlank(message = "Informe a justificativa para o prazo excepcional de devolução.")
        @Size(max = 500, message = "Justificativa deve ter no máximo 500 caracteres.")
        String justificativa
) {
}
