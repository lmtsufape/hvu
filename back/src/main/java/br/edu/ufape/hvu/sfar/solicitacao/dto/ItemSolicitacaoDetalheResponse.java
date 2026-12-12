package br.edu.ufape.hvu.sfar.solicitacao.dto;

import java.util.List;

public record ItemSolicitacaoDetalheResponse(
        long id,
        long produtoId,
        String produtoCodigo,
        String produtoNome,
        String unidadeMedida,
        boolean controleEspecial,
        boolean exigeReceituario,
        int quantidadeSolicitada,
        int quantidadeDispensada,
        int quantidadeRestante,
        String observacao,
        Integer saldoDisponivelEstoque,
        Double mediaHistoricaMedico,
        boolean acimaMediaHistorica,
        List<DispensacaoItemResponse> dispensacoes
) {
}
