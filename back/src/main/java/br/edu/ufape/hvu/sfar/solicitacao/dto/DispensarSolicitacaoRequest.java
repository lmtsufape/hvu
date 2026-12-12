package br.edu.ufape.hvu.sfar.solicitacao.dto;

import java.util.List;
import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.Size;

@JsonIgnoreProperties(ignoreUnknown = false)
public record DispensarSolicitacaoRequest(
        @NotEmpty(message = "Informe ao menos um item para dispensação.")
        List<@Valid DispensarItemRequest> dispensacoes,

        @Size(max = 2000, message = "Observações do farmacêutico devem ter no máximo 2000 caracteres.")
        String observacoesFarmaceutico
) {
}
