package br.edu.ufape.hvu.sfar.estoque.dto;

public record IndicadoresEstoqueResponse(
        long totalProdutosComLote,
        long totalLotesAtivos,
        long lotesVencidos,
        long lotesVencendo60Dias,
        long produtosAbaixoMinimo,
        long lotesOciosos,
        int diasAlertaVencimento,
        int diasItemOcioso
) {
}
