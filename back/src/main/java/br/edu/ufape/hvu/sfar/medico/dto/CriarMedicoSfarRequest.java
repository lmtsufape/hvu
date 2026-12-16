package br.edu.ufape.hvu.sfar.medico.dto;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

@JsonIgnoreProperties(ignoreUnknown = false)
public record CriarMedicoSfarRequest(
        @NotBlank(message = "O nome do médico é obrigatório.")
        @Size(max = 255, message = "O nome do médico deve ter no máximo 255 caracteres.")
        String nome,

        @NotBlank(message = "O e-mail do médico é obrigatório.")
        @Email(message = "Informe um e-mail válido.")
        @Size(max = 255, message = "O e-mail deve ter no máximo 255 caracteres.")
        String email,

        @NotBlank(message = "O CPF do médico é obrigatório.")
        @Size(min = 11, max = 14, message = "Informe um CPF válido.")
        String cpf,

        @Size(max = 30, message = "O telefone deve ter no máximo 30 caracteres.")
        String telefone,

        @NotBlank(message = "O CRMV é obrigatório.")
        @Size(max = 40, message = "O CRMV deve ter no máximo 40 caracteres.")
        String crmv,

        @NotBlank(message = "A senha inicial é obrigatória.")
        @Size(min = 8, max = 128, message = "A senha deve ter entre 8 e 128 caracteres.")
        String senha,

        Boolean somenteFarmacia
) {
    public CriarMedicoSfarRequest(
            String nome,
            String email,
            String cpf,
            String telefone,
            String crmv,
            String senha) {
        this(nome, email, cpf, telefone, crmv, senha, false);
    }
}
