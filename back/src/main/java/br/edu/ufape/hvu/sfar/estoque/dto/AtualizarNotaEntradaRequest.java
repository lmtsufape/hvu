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
public record AtualizarNotaEntradaRequest(
        @NotNull(message = "O fornecedor é obrigatório.")
        @Positive(message = "Informe um fornecedor válido.")
        Long fornecedorId,

        @NotBlank(message = "O número da nota fiscal é obrigatório.")
        @Size(max = 60, message = "O número da nota fiscal deve ter no máximo 60 caracteres.")
        String numeroNotaFiscal,

        @Size(max = 20, message = "A série deve ter no máximo 20 caracteres.")
        String serie,

        @NotNull(message = "A data de emissão é obrigatória.")
        LocalDate dataEmissao,

        @NotNull(message = "A data de recebimento é obrigatória.")
        LocalDate dataRecebimento,

        @NotNull(message = "O valor total é obrigatório.")
        @DecimalMin(value = "0.00", message = "O valor total não pode ser negativo.")
        BigDecimal valorTotal,

        @Size(max = 120, message = "O processo vinculado deve ter no máximo 120 caracteres.")
        String processoVinculado,

        @NotBlank(message = "O ateste técnico é obrigatório.")
        @Size(max = 255, message = "O ateste técnico deve ter no máximo 255 caracteres.")
        String atesteTecnico,

        @Size(max = 2000, message = "A observação deve ter no máximo 2000 caracteres.")
        String observacao
) {
}
