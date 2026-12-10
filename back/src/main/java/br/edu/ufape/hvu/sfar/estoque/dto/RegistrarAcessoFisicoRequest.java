package br.edu.ufape.hvu.sfar.estoque.dto;

import java.time.LocalDateTime;
import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

@JsonIgnoreProperties(ignoreUnknown = false)
public record RegistrarAcessoFisicoRequest(
        @NotBlank(message = "Nome do visitante é obrigatório.")
        @Size(max = 255, message = "Nome do visitante deve ter no máximo 255 caracteres.")
        String nomeVisitante,

        @NotBlank(message = "CPF do visitante é obrigatório.")
        @Size(max = 20, message = "CPF deve ter no máximo 20 caracteres.")
        String cpf,

        LocalDateTime dataHoraEntrada,

        @NotBlank(message = "Finalidade do acesso é obrigatória.")
        @Size(max = 255, message = "Finalidade deve ter no máximo 255 caracteres.")
        String finalidade,

        @NotBlank(message = "Servidor acompanhante é obrigatório.")
        @Size(max = 255, message = "Acompanhante deve ter no máximo 255 caracteres.")
        String acompanhante,

        @Size(max = 2000, message = "Observação deve ter no máximo 2000 caracteres.")
        String observacao
) {
}
