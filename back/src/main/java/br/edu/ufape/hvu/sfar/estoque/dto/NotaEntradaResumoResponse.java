package br.edu.ufape.hvu.sfar.estoque.dto;

import java.math.BigDecimal;
import java.time.LocalDate;

public record NotaEntradaResumoResponse(
        long id,
        String numeroNotaFiscal,
        String serie,
        LocalDate dataEmissao,
        LocalDate dataRecebimento,
        long fornecedorId,
        String fornecedorNome,
        String atesteTecnico,
        String processoVinculado,
        BigDecimal valorTotal,
        boolean possuiPdf,
        String arquivoPdfNome,
        long quantidadeItens
) {
}
