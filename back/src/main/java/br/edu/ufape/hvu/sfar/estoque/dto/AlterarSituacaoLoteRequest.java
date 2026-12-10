package br.edu.ufape.hvu.sfar.estoque.dto;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import br.edu.ufape.hvu.sfar.estoque.domain.SituacaoLote;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

@JsonIgnoreProperties(ignoreUnknown = false)
public record AlterarSituacaoLoteRequest(
        @NotNull(message = "Situação do lote é obrigatória.")
        SituacaoLote situacao,

        @Size(max = 255, message = "Justificativa deve ter no máximo 255 caracteres.")
        String justificativa
) {
}
