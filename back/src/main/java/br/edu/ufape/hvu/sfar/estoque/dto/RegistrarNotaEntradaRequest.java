package br.edu.ufape.hvu.sfar.estoque.dto;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;
import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import jakarta.validation.Valid;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.Size;

@JsonIgnoreProperties(ignoreUnknown = false)
public record RegistrarNotaEntradaRequest(
        @NotNull(message = "Fornecedor é obrigatório.")
        @Positive(message = "Fornecedor informado é inválido.")
        Long fornecedorId,

        @NotBlank(message = "Número da nota fiscal é obrigatório.")
        @Size(max = 60, message = "Número da nota fiscal deve ter no máximo 60 caracteres.")
        String numeroNotaFiscal,

        @Size(max = 20, message = "Série deve ter no máximo 20 caracteres.")
        String serie,

        @NotNull(message = "Data de emissão é obrigatória.")
        LocalDate dataEmissao,

        @NotNull(message = "Data de recebimento é obrigatória.")
        LocalDate dataRecebimento,

        @NotNull(message = "Valor total da nota fiscal é obrigatório.")
        @DecimalMin(value = "0.00", message = "Valor total da nota fiscal não pode ser negativo.")
        BigDecimal valorTotal,

        @Size(max = 120, message = "Processo vinculado deve ter no máximo 120 caracteres.")
        String processoVinculado,

        @NotBlank(message = "Ateste técnico é obrigatório.")
        @Size(max = 255, message = "Ateste técnico deve ter no máximo 255 caracteres.")
        String atesteTecnico,

        @Size(max = 2000, message = "Observação deve ter no máximo 2000 caracteres.")
        String observacao,

        @NotEmpty(message = "Informe ao menos um item na nota de entrada.")
        List<@Valid ItemNotaEntradaRequest> itens
) {
}
