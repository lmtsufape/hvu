package br.edu.ufape.hvu.sfar.solicitacao.dto;

import java.util.List;

public record UltimaSolicitacaoRepetirResponse(
        long solicitacaoOrigemId,
        String numeroProtocoloOrigem,
        Long animalId,
        String animalNome,
        String animalProntuario,
        String pacienteAvulso,
        String setor,
        String observacoesMedico,
        List<ItemRepetirResponse> itens
) {
    public record ItemRepetirResponse(
            long produtoId,
            String produtoCodigo,
            String produtoNome,
            String unidadeMedida,
            boolean controleEspecial,
            boolean exigeReceituario,
            int quantidadeSolicitada,
            String observacao
    ) {
    }
}
