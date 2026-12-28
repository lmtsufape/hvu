package br.edu.ufape.hvu.sfar.produto.dto;

import java.math.BigDecimal;

public record ProdutoOptionResponse(
        long id,
        String codigo,
        String nome,
        String unidadeMedida,
        boolean controleEspecial,
        boolean exigeReceituario,
        boolean fracionavel,
        BigDecimal conteudoPorUnidade,
        String unidadeConteudo
) {
}
