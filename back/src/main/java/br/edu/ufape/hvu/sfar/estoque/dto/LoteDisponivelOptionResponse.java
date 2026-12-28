package br.edu.ufape.hvu.sfar.estoque.dto;

import java.math.BigDecimal;
import java.time.LocalDate;

public record LoteDisponivelOptionResponse(
        long loteId,
        long produtoId,
        String produtoCodigo,
        String produtoNome,
        String numeroLote,
        LocalDate dataValidade,
        int quantidadeAtual,
        String localizacaoArmazenamento,
        BigDecimal conteudoPorUnidade,
        String unidadeConteudo,
        BigDecimal conteudoAbertoAtual,
        BigDecimal saldoTotalConteudo
) {
    public boolean fracionavel() {
        return conteudoPorUnidade != null && conteudoPorUnidade.compareTo(BigDecimal.ZERO) > 0;
    }
}
