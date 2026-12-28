package br.edu.ufape.hvu.sfar.estoque.dto;

import java.math.BigDecimal;
import java.time.LocalDate;
import br.edu.ufape.hvu.sfar.estoque.domain.SituacaoLote;

public record LoteNotaResumoResponse(
        long loteId,
        long produtoId,
        String produtoCodigo,
        String produtoNome,
        String unidadeMedida,
        String numeroLote,
        String fabricante,
        LocalDate dataFabricacao,
        LocalDate dataValidade,
        int quantidadeInicial,
        int quantidadeAtual,
        BigDecimal valorUnitarioCompra,
        BigDecimal valorTotalInicial,
        String localizacaoArmazenamento,
        SituacaoLote situacao,
        boolean fracionavel,
        BigDecimal conteudoPorUnidade,
        String unidadeConteudo,
        BigDecimal conteudoAbertoAtual,
        BigDecimal saldoTotalConteudo
) {
}
