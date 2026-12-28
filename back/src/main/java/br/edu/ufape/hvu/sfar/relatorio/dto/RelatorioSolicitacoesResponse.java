package br.edu.ufape.hvu.sfar.relatorio.dto;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;
import br.edu.ufape.hvu.sfar.solicitacao.domain.CategoriaSolicitacao;
import br.edu.ufape.hvu.sfar.solicitacao.domain.StatusSolicitacao;

public record RelatorioSolicitacoesResponse(
        long totalSolicitacoes,
        long contingenciasARegularizar48h,
        long contingenciasSuspensas,
        long canceladasNaoRetirada,
        long totalDevolucoesConferidas,
        long totalMovimentacoesPeriodo,
        List<SerieSemanalItem> serieSemanal,
        List<TopItemSolicitado> topItensSolicitados,
        List<SolicitacaoRelatorioRow> solicitacoes
) {
    public record SerieSemanalItem(
            String semanaLabel,
            long geral,
            long contingencia
    ) {
    }

    public record TopItemSolicitado(
            long produtoId,
            String produtoCodigo,
            String produtoNome,
            BigDecimal totalSolicitado,
            BigDecimal totalDispensado,
            String unidadeMedida
    ) {
    }

    public record SolicitacaoRelatorioRow(
            long id,
            String numeroProtocolo,
            LocalDateTime dataCriacao,
            CategoriaSolicitacao categoria,
            StatusSolicitacao status,
            boolean contingencia,
            boolean contingenciaRegularizada,
            LocalDateTime prazoRegularizacaoContingencia,
            String medicoNome,
            String medicoCrmv,
            String setor,
            String animalNome,
            String animalProntuario,
            long quantidadeItens
    ) {
    }
}
