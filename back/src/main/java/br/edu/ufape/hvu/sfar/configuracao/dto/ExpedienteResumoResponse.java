package br.edu.ufape.hvu.sfar.configuracao.dto;

import java.time.LocalTime;

public record ExpedienteResumoResponse(
        LocalTime inicioManha,
        LocalTime fimManha,
        LocalTime inicioTarde,
        LocalTime fimTarde,
        LocalTime janelaKitInicio,
        LocalTime janelaKitFim,
        int diasUteisRetirada,
        int horasUteisContingencia,
        int horasAntecedenciaKit,
        int diasUteisDevolucaoKit
) {
}
