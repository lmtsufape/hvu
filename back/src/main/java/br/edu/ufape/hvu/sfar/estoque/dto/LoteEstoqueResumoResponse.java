package br.edu.ufape.hvu.sfar.estoque.dto;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import br.edu.ufape.hvu.sfar.estoque.domain.SituacaoLote;

public record LoteEstoqueResumoResponse(
        long loteId,
        long produtoId,
        String produtoCodigo,
        String produtoNome,
        String produtoDescricao,
        String categoria,
        String unidadeMedida,
        boolean controleEspecial,
        String documentoRegistro,
        int estoqueMinimo,
        Integer estoqueMaximo,
        BigDecimal saldoDisponivelProduto,
        boolean abaixoDoMinimo,
        String numeroLote,
        String fabricante,
        LocalDate dataFabricacao,
        LocalDate dataValidade,
        int quantidadeInicial,
        int quantidadeAtual,
        BigDecimal valorUnitarioCompra,
        BigDecimal valorTotalAtual,
        String localizacaoArmazenamento,
        SituacaoLote situacao,
        Long notaEntradaId,
        String numeroNotaFiscal,
        String fornecedorNome,
        LocalDateTime ultimaMovimentacaoEm,
        boolean fracionavel,
        BigDecimal conteudoPorUnidade,
        String unidadeConteudo,
        BigDecimal conteudoAbertoAtual,
        BigDecimal saldoTotalConteudo
) {
}
