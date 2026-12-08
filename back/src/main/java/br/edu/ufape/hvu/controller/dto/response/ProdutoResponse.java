package br.edu.ufape.hvu.controller.dto.response;

import lombok.Builder;
import lombok.Getter;

@Getter
@Builder
public class ProdutoResponse {
    private long id;
    private String codigo;
    private String nome;
    private String descricao;
    private String categoria;
    private String unidadeMedida;
    private double valorUnitario;
    private String documentoRegistro;
    private boolean ativo;
}
