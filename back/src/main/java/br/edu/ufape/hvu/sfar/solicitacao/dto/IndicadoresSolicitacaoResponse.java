package br.edu.ufape.hvu.sfar.solicitacao.dto;

public record IndicadoresSolicitacaoResponse(
        long abertas,
        long emAnalise,
        long disponiveisRetirada,
        long atendidasParcialmente,
        long concluidas,
        long comAlertaReserva,
        long kitsAguardandoDevolucao,
        long contingenciasPendentes
) {
}
