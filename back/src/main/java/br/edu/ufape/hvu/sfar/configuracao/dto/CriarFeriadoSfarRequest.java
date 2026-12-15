package br.edu.ufape.hvu.sfar.configuracao.dto;

import java.time.LocalDate;
import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

@JsonIgnoreProperties(ignoreUnknown = false)
public record CriarFeriadoSfarRequest(
        @NotNull(message = "A data do feriado é obrigatória.")
        LocalDate data,

        @NotBlank(message = "A descrição do feriado é obrigatória.")
        @Size(max = 160, message = "A descrição deve ter no máximo 160 caracteres.")
        String descricao,

        Boolean recorrenteAnual
) {
}
