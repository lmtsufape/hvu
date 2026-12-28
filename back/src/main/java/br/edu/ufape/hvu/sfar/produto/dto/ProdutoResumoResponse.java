package br.edu.ufape.hvu.sfar.produto.dto;

import java.math.BigDecimal;

public record ProdutoResumoResponse(
        long id,
        String codigo,
        String nome,
        String categoria,
        String unidadeMedida,
        double valorUnitario,
        boolean controleEspecial,
        boolean exigeReceituario,
        int estoqueMinimo,
        Integer estoqueMaximo,
        boolean ativo,
        boolean fracionavel,
        BigDecimal conteudoPorUnidade,
        String unidadeConteudo
) {
}
