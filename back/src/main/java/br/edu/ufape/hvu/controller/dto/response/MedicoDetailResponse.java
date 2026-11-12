package br.edu.ufape.hvu.controller.dto.response;

import java.util.List;
import lombok.Builder;
import lombok.Getter;

@Getter
@Builder
public class MedicoDetailResponse {
    private Long id;
    private String email;
    private String cpf;
    private String telefone;
    private String nome;
    private String userId;
    private EnderecoResponse endereco;
    private String crmv;
    private List<EspecialidadeResponse> especialidade;
    private InstituicaoResponse instituicao;
}
