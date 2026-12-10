package br.edu.ufape.hvu.controller.dto.response;

import lombok.Builder;
import lombok.Getter;

@Getter
@Builder
public class FornecedorResponse {
    private long id;
    private String nome;
    private String cnpj;
    private String contato;
    private String email;
    private boolean ativo;
}
