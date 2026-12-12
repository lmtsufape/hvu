package br.edu.ufape.hvu.sfar.solicitacao.dto;

import java.time.LocalDate;

public record DevolucaoItemMedicoResponse(
        long id,
        long itemSolicitacaoId,
        String produtoCodigo,
        String produtoNome,
        long loteId,
        String numeroLote,
        LocalDate dataValidade,
        int quantidadeInformada,
        String observacao,
        boolean conferido
) {
}
