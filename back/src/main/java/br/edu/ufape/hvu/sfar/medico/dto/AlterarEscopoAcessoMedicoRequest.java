package br.edu.ufape.hvu.sfar.medico.dto;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import jakarta.validation.constraints.NotNull;

@JsonIgnoreProperties(ignoreUnknown = false)
public record AlterarEscopoAcessoMedicoRequest(
        @NotNull(message = "Informe o escopo de acesso do solicitante.")
        Boolean somenteFarmacia
) {
}
