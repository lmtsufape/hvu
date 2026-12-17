package br.edu.ufape.hvu.sfar.estoque.dto;

import java.time.LocalDate;
import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

@JsonIgnoreProperties(ignoreUnknown = false)
public record AlterarValidadeLoteRequest(
        @NotNull(message = "A nova data de validade é obrigatória.")
        LocalDate novaDataValidade,

        @NotBlank(message = "Informe a justificativa para alteração da data de validade.")
        @Size(max = 500, message = "A justificativa deve ter no máximo 500 caracteres.")
        String justificativa
) {
}
