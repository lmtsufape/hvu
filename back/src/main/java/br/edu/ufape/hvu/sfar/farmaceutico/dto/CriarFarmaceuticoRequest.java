package br.edu.ufape.hvu.sfar.farmaceutico.dto;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

@JsonIgnoreProperties(ignoreUnknown = false)
public record CriarFarmaceuticoRequest(
        @NotBlank(message = "Nome do farmacêutico é obrigatório.")
        @Size(max = 255, message = "Nome deve ter no máximo 255 caracteres.")
        String nome,

        @NotBlank(message = "E-mail é obrigatório.")
        @Email(message = "E-mail informado é inválido.")
        @Size(max = 255, message = "E-mail deve ter no máximo 255 caracteres.")
        String email,

        @NotBlank(message = "CPF é obrigatório.")
        @Size(max = 20, message = "CPF deve ter no máximo 20 caracteres.")
        String cpf,

        @Size(max = 30, message = "Telefone deve ter no máximo 30 caracteres.")
        String telefone,

        @NotBlank(message = "CRF é obrigatório.")
        @Size(max = 30, message = "CRF deve ter no máximo 30 caracteres.")
        String crf,

        @NotBlank(message = "Senha é obrigatória.")
        @Size(min = 6, max = 100, message = "Senha deve ter entre 6 e 100 caracteres.")
        String senha
) {
}
