package br.edu.ufape.hvu.sfar.solicitacao.dto;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;

public record ModeloKitResponse(
        long id,
        String nome,
        String descricao,
        boolean ativo,
        LocalDateTime criadoEm,
        List<ItemModeloKitResponse> itens
) {
    public record ItemModeloKitResponse(
            long id,
            long produtoId,
            String produtoCodigo,
            String produtoNome,
            String unidadeMedida,
            boolean controleEspecial,
            boolean exigeReceituario,
            BigDecimal quantidadePadrao,
            String observacao,
            boolean fracionavel,
            BigDecimal conteudoPorUnidade,
            String unidadeConteudo
    ) {
    }
}
