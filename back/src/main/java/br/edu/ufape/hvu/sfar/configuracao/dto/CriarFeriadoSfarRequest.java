package br.edu.ufape.hvu.sfar.configuracao.dto;

import java.time.LocalDate;
import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

@JsonIgnoreProperties(ignoreUnknown = false)
public record CriarFeriadoSfarRequest(
        @NotNull(message = "A data inicial do feriado/recesso é obrigatória.")
        LocalDate data,

        LocalDate dataFim,

        @NotBlank(message = "A descrição do feriado/recesso é obrigatória.")
        @Size(max = 160, message = "A descrição deve ter no máximo 160 caracteres.")
        String descricao,

        Boolean recorrenteAnual
) {
    public CriarFeriadoSfarRequest(LocalDate data, String descricao, Boolean recorrenteAnual) {
        this(data, data, descricao, recorrenteAnual);
    }
}
