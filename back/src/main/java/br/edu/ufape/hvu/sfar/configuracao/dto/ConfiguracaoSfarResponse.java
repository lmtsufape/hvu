package br.edu.ufape.hvu.sfar.configuracao.dto;

import java.time.LocalDateTime;
import java.time.LocalTime;

public record ConfiguracaoSfarResponse(
        LocalTime inicioManha,
        LocalTime fimManha,
        LocalTime inicioTarde,
        LocalTime fimTarde,
        LocalTime janelaKitInicio,
        LocalTime janelaKitFim,
        int diasUteisRetirada,
        int diasUteisProrrogacaoRetirada,
        int horasUteisContingencia,
        int horasAntecedenciaKit,
        int diasUteisDevolucaoKit,
        int diasAlertaVencimento,
        int diasItemOcioso,
        LocalDateTime atualizadoEm,
        String atualizadoPorNome
) {
}
