package br.edu.ufape.hvu.sfar.estoque.dto;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;

public record NotaEntradaDetalheResponse(
        long id,
        String numeroNotaFiscal,
        String serie,
        LocalDate dataEmissao,
        LocalDate dataRecebimento,
        long fornecedorId,
        String fornecedorNome,
        String fornecedorCnpj,
        String farmaceuticoNome,
        String farmaceuticoCrf,
        BigDecimal valorTotal,
        String processoVinculado,
        String atesteTecnico,
        String observacao,
        boolean possuiPdf,
        String arquivoPdfNome,
        LocalDateTime criadoEm,
        List<LoteNotaResumoResponse> itens
) {
}
