package br.edu.ufape.hvu.sfar.solicitacao.dto;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import jakarta.validation.constraints.Size;

@JsonIgnoreProperties(ignoreUnknown = false)
public record AutorizarUrgenciaKitRequest(
        @Size(max = 500, message = "Observação deve ter no máximo 500 caracteres.")
        String observacao
) {
}
