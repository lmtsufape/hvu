package br.edu.ufape.hvu.sfar.solicitacao.dto;

import java.time.LocalDateTime;
import java.util.List;
import br.edu.ufape.hvu.sfar.shared.integration.AnimalResumoSfar;
import br.edu.ufape.hvu.sfar.solicitacao.domain.CategoriaSolicitacao;
import br.edu.ufape.hvu.sfar.solicitacao.domain.StatusSolicitacao;

public record SolicitacaoDetalheResponse(
        long id,
        String numeroProtocolo,
        CategoriaSolicitacao categoria,
        StatusSolicitacao status,
        boolean contingencia,
        String justificativaContingencia,
        LocalDateTime prazoRegularizacaoContingencia,
        LocalDateTime dataCriacao,
        LocalDateTime dataProcedimento,
        LocalDateTime prazoMontagem,
        LocalDateTime dataLimiteRetirada,
        LocalDateTime dataLimiteDevolucaoKit,
        int prorrogacoesRetirada,
        boolean podeProrrogarRetirada,
        String justificativaProrrogacao,
        LocalDateTime entregueEm,
        LocalDateTime confirmadoRecebimentoEm,
        boolean foraExpediente,
        String justificativaForaExpediente,
        boolean alertaReservaPessoal,
        String justificativaReservaPessoal,
        long medicoId,
        String medicoNome,
        String medicoCrmv,
        String farmaceuticoNome,
        String farmaceuticoCrf,
        AnimalResumoSfar animal,
        String observacoesMedico,
        String observacoesFarmaceutico,
        String motivoCancelamento,
        List<ItemSolicitacaoDetalheResponse> itens,
        List<HistoricoSolicitacaoItemResponse> historico
) {
}
