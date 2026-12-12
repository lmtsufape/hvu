package br.edu.ufape.hvu.sfar.solicitacao.dto;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

@JsonIgnoreProperties(ignoreUnknown = false)
public record RegularizarContingenciaRequest(
        @NotBlank(message = "Informe o registro ou justificativa de regularização da contingência.")
        @Size(max = 2000, message = "Observação de regularização deve ter no máximo 2000 caracteres.")
        String observacao
) {
}
