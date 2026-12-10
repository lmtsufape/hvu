package br.edu.ufape.hvu.sfar.produto.dto;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import jakarta.validation.constraints.NotNull;

@JsonIgnoreProperties(ignoreUnknown = false)
public record AlterarStatusProdutoRequest(
        @NotNull(message = "Status de ativação do produto é obrigatório.")
        Boolean ativo
) {
}
