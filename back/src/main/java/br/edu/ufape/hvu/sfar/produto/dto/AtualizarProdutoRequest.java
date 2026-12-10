package br.edu.ufape.hvu.sfar.produto.dto;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

@JsonIgnoreProperties(ignoreUnknown = false)
public record AtualizarProdutoRequest(
        @NotBlank(message = "Código do produto é obrigatório.")
        @Size(max = 255, message = "Código do produto deve ter no máximo 255 caracteres.")
        String codigo,

        @NotBlank(message = "Nome do produto é obrigatório.")
        @Size(max = 255, message = "Nome do produto deve ter no máximo 255 caracteres.")
        String nome,

        @Size(max = 1000, message = "Descrição deve ter no máximo 1000 caracteres.")
        String descricao,

        @NotBlank(message = "Categoria do produto é obrigatória.")
        @Size(max = 255, message = "Categoria do produto deve ter no máximo 255 caracteres.")
        String categoria,

        @NotBlank(message = "Unidade de medida é obrigatória.")
        @Size(max = 255, message = "Unidade de medida deve ter no máximo 255 caracteres.")
        String unidadeMedida,

        @NotNull(message = "Valor unitário é obrigatório.")
        @DecimalMin(value = "0.0", inclusive = true, message = "Valor unitário deve ser maior ou igual a zero.")
        Double valorUnitario,

        @Size(max = 255, message = "Documento de registro deve ter no máximo 255 caracteres.")
        String documentoRegistro,

        Boolean controleEspecial,

        Boolean exigeReceituario,

        @Min(value = 0, message = "Estoque mínimo deve ser maior ou igual a zero.")
        Integer estoqueMinimo,

        @Min(value = 0, message = "Estoque máximo deve ser maior ou igual a zero.")
        Integer estoqueMaximo,

        Boolean ativo
) {
}
