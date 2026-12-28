package br.edu.ufape.hvu.sfar.farmaceutico.dto;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

@JsonIgnoreProperties(ignoreUnknown = false)
public record CompletarPrimeiroAcessoFarmaceuticoRequest(
        @NotBlank(message = "O nome do farmacêutico é obrigatório.")
        @Size(min = 3, max = 255, message = "O nome deve ter entre 3 e 255 caracteres.")
        String nome,

        @NotBlank(message = "O e-mail é obrigatório.")
        @Email(message = "Informe um e-mail válido.")
        @Size(max = 255, message = "O e-mail deve ter no máximo 255 caracteres.")
        String email,

        @NotBlank(message = "O CPF é obrigatório.")
        @Size(max = 20, message = "O CPF deve ter no máximo 20 caracteres.")
        String cpf,

        @Size(max = 30, message = "O telefone deve ter no máximo 30 caracteres.")
        String telefone,

        @NotBlank(message = "O número do CRF é obrigatório.")
        @Size(max = 30, message = "O CRF deve ter no máximo 30 caracteres.")
        String crf
) {
}
