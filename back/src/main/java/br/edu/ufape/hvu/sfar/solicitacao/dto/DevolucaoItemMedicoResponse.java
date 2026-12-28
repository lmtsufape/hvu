package br.edu.ufape.hvu.sfar.solicitacao.dto;

import java.math.BigDecimal;
import java.time.LocalDate;

public record DevolucaoItemMedicoResponse(
        long id,
        long itemSolicitacaoId,
        String produtoCodigo,
        String produtoNome,
        long loteId,
        String numeroLote,
        LocalDate dataValidade,
        BigDecimal quantidadeInformada,
        String observacao,
        boolean conferido,
        String unidadeMedida
) {
}
