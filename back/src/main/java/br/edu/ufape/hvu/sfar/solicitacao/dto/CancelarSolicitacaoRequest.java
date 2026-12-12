package br.edu.ufape.hvu.sfar.solicitacao.dto;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

@JsonIgnoreProperties(ignoreUnknown = false)
public record CancelarSolicitacaoRequest(
        @NotBlank(message = "Motivo do cancelamento é obrigatório.")
        @Size(max = 500, message = "Motivo deve ter no máximo 500 caracteres.")
        String motivo
) {
}
