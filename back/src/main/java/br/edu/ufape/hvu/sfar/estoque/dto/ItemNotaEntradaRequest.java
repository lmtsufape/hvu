package br.edu.ufape.hvu.sfar.estoque.dto;

import java.math.BigDecimal;
import java.time.LocalDate;
import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.Size;

@JsonIgnoreProperties(ignoreUnknown = false)
public record ItemNotaEntradaRequest(
        @NotNull(message = "Produto é obrigatório.")
        @Positive(message = "Produto informado é inválido.")
        Long produtoId,

        @NotBlank(message = "Número do lote é obrigatório.")
        @Size(max = 80, message = "Número do lote deve ter no máximo 80 caracteres.")
        String numeroLote,

        @NotBlank(message = "Fabricante é obrigatório.")
        @Size(max = 160, message = "Fabricante deve ter no máximo 160 caracteres.")
        String fabricante,

        LocalDate dataFabricacao,

        @NotNull(message = "Data de validade é obrigatória.")
        LocalDate dataValidade,

        @NotNull(message = "Quantidade é obrigatória.")
        @Positive(message = "Quantidade deve ser maior que zero.")
        Integer quantidade,

        @NotNull(message = "Valor unitário de compra é obrigatório.")
        @DecimalMin(value = "0.00", message = "Valor unitário de compra não pode ser negativo.")
        BigDecimal valorUnitarioCompra,

        @Size(max = 120, message = "Localização de armazenamento deve ter no máximo 120 caracteres.")
        String localizacaoArmazenamento,

        @DecimalMin(value = "0.001", message = "Conteúdo por frasco/unidade deve ser maior que zero.")
        BigDecimal conteudoPorUnidade,

        @Size(max = 30, message = "Unidade de conteúdo deve ter no máximo 30 caracteres.")
        String unidadeConteudo
) {
    public ItemNotaEntradaRequest(
            Long produtoId,
            String numeroLote,
            String fabricante,
            LocalDate dataFabricacao,
            LocalDate dataValidade,
            Integer quantidade,
            BigDecimal valorUnitarioCompra,
            String localizacaoArmazenamento) {
        this(produtoId, numeroLote, fabricante, dataFabricacao, dataValidade,
                quantidade, valorUnitarioCompra, localizacaoArmazenamento, null, null);
    }
}
