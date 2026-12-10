package br.edu.ufape.hvu.sfar.fornecedor.dto;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import br.edu.ufape.hvu.sfar.shared.validation.CnpjValido;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

@JsonIgnoreProperties(ignoreUnknown = false)
public record AtualizarFornecedorRequest(
        @NotBlank(message = "Nome do fornecedor é obrigatório.")
        @Size(max = 255, message = "Nome do fornecedor deve ter no máximo 255 caracteres.")
        String nome,

        @Size(max = 255, message = "Nome fantasia deve ter no máximo 255 caracteres.")
        String nomeFantasia,

        @NotBlank(message = "CNPJ do fornecedor é obrigatório.")
        @CnpjValido(message = "CNPJ do fornecedor inválido.")
        String cnpj,

        @Size(max = 255, message = "Contato deve ter no máximo 255 caracteres.")
        String contato,

        @Email(message = "E-mail do fornecedor inválido.")
        @Size(max = 255, message = "E-mail deve ter no máximo 255 caracteres.")
        String email,

        Boolean ativo
) {
}
