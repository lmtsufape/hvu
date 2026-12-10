package br.edu.ufape.hvu.sfar.produto.dto;

public record ProdutoOptionResponse(
        long id,
        String codigo,
        String nome,
        String unidadeMedida,
        boolean controleEspecial,
        boolean exigeReceituario
) {
}
