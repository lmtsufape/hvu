package br.edu.ufape.hvu.sfar.fornecedor.dto;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import jakarta.validation.constraints.NotNull;

@JsonIgnoreProperties(ignoreUnknown = false)
public record AlterarStatusFornecedorRequest(
        @NotNull(message = "Status de ativação do fornecedor é obrigatório.")
        Boolean ativo
) {
}
