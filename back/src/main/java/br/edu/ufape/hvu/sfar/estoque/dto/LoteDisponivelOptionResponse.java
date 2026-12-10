package br.edu.ufape.hvu.sfar.estoque.dto;

import java.time.LocalDate;

public record LoteDisponivelOptionResponse(
        long loteId,
        long produtoId,
        String produtoCodigo,
        String produtoNome,
        String numeroLote,
        LocalDate dataValidade,
        int quantidadeAtual,
        String localizacaoArmazenamento
) {
}
