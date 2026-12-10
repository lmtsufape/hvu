package br.edu.ufape.hvu.sfar.produto.dto;

public record ProdutoDetalheResponse(
        long id,
        String codigo,
        String nome,
        String descricao,
        String categoria,
        String unidadeMedida,
        double valorUnitario,
        String documentoRegistro,
        boolean controleEspecial,
        boolean exigeReceituario,
        int estoqueMinimo,
        Integer estoqueMaximo,
        boolean ativo
) {
}
