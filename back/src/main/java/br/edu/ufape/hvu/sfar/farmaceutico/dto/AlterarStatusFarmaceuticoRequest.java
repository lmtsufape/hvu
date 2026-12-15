package br.edu.ufape.hvu.sfar.farmaceutico.dto;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import jakarta.validation.constraints.NotNull;

@JsonIgnoreProperties(ignoreUnknown = false)
public record AlterarStatusFarmaceuticoRequest(
        @NotNull(message = "O status ativo é obrigatório.")
        Boolean ativo
) {
}
