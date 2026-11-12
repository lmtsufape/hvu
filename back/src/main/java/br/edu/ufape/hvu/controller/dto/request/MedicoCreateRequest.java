package br.edu.ufape.hvu.controller.dto.request;

import java.util.List;
import jakarta.validation.Valid;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

@Getter
@Setter
@NoArgsConstructor
public class MedicoCreateRequest {

    private long id;

    @NotBlank(message = "Email não pode estar em branco")
    @Email(message = "Forneça um endereço de email correto")
    private String email;

    private String senha;
    private String cpf;
    private String telefone;
    private String nome;
    private String userId;

    @Valid
    private EnderecoRequest endereco;

    @NotNull(message = "Crmv não pode estar em branco")
    private String crmv;

    @NotNull(message = "Especialidade é obrigatória")
    private List<EspecialidadeRequest> especialidade;

    private InstituicaoRequest instituicao;
}
