package br.edu.ufape.hvu.controller.dto.request;

import br.edu.ufape.hvu.validation.CnpjValido;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

@Getter
@Setter
@NoArgsConstructor
public class FornecedorRequest {

    @NotBlank(message = "Nome do fornecedor é obrigatório")
    @Size(max = 255, message = "Nome do fornecedor deve ter no máximo 255 caracteres")
    private String nome;

    @NotBlank(message = "CNPJ do fornecedor é obrigatório")
    @CnpjValido(message = "CNPJ do fornecedor inválido")
    private String cnpj;

    @Size(max = 255, message = "Contato do fornecedor deve ter no máximo 255 caracteres")
    private String contato;

    @Email(message = "E-mail do fornecedor inválido")
    @Size(max = 255, message = "E-mail do fornecedor deve ter no máximo 255 caracteres")
    private String email;

    private Boolean ativo;
}
