package br.edu.ufape.hvu.sfar.solicitacao.dto;

import java.math.BigDecimal;
import java.util.List;

public record ItemSolicitacaoDetalheResponse(
        long id,
        long produtoId,
        String produtoCodigo,
        String produtoNome,
        String unidadeMedida,
        boolean controleEspecial,
        boolean exigeReceituario,
        BigDecimal quantidadeSolicitada,
        BigDecimal quantidadeDispensada,
        BigDecimal quantidadeRestante,
        BigDecimal quantidadeDevolvida,
        BigDecimal quantidadeDescartada,
        BigDecimal quantidadeReservadaAtiva,
        String observacao,
        BigDecimal saldoDisponivelEstoque,
        Double mediaHistoricaMedico,
        boolean acimaMediaHistorica,
        List<DispensacaoItemResponse> dispensacoes,
        List<ReservaKitItemResponse> reservas,
        boolean fracionavel,
        BigDecimal conteudoPorUnidade,
        String unidadeConteudo
) {
}
