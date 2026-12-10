package br.edu.ufape.hvu.controller.dto.request;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.PositiveOrZero;
import jakarta.validation.constraints.Size;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

@Getter
@Setter
@NoArgsConstructor
public class ProdutoRequest {

    @NotBlank(message = "Código do produto é obrigatório")
    @Size(max = 255, message = "Código do produto deve ter no máximo 255 caracteres")
    private String codigo;

    @NotBlank(message = "Nome do produto é obrigatório")
    @Size(max = 255, message = "Nome do produto deve ter no máximo 255 caracteres")
    private String nome;

    @Size(max = 1000, message = "Descrição do produto deve ter no máximo 1000 caracteres")
    private String descricao;

    @NotBlank(message = "Categoria do produto é obrigatória")
    @Size(max = 255, message = "Categoria do produto deve ter no máximo 255 caracteres")
    private String categoria;

    @NotBlank(message = "Unidade de medida é obrigatória")
    @Size(max = 255, message = "Unidade de medida deve ter no máximo 255 caracteres")
    private String unidadeMedida;

    @NotNull(message = "Valor unitário é obrigatório")
    @PositiveOrZero(message = "Valor unitário deve ser maior ou igual a zero")
    private Double valorUnitario;

    @Size(max = 255, message = "Documento de registro deve ter no máximo 255 caracteres")
    private String documentoRegistro;

    private Boolean ativo;
}
