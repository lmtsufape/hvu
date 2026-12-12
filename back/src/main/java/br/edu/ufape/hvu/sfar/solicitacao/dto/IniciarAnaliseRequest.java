package br.edu.ufape.hvu.sfar.solicitacao.dto;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import jakarta.validation.constraints.Size;

@JsonIgnoreProperties(ignoreUnknown = false)
public record IniciarAnaliseRequest(
        @Size(max = 2000, message = "Observações do farmacêutico devem ter no máximo 2000 caracteres.")
        String observacoesFarmaceutico
) {
}
