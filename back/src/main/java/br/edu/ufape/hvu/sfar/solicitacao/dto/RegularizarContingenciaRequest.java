package br.edu.ufape.hvu.sfar.solicitacao.dto;

import java.util.List;
import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

@JsonIgnoreProperties(ignoreUnknown = false)
public record RegularizarContingenciaRequest(
        @NotBlank(message = "Informe o registro ou justificativa de comprovação da contingência.")
        @Size(max = 2000, message = "Observação de comprovação deve ter no máximo 2000 caracteres.")
        String observacao,

        List<@Valid DispensarItemRequest> dispensacoes
) {
    public RegularizarContingenciaRequest(String observacao) {
        this(observacao, null);
    }
}
