package br.edu.ufape.hvu.sfar.shared.domain;

import java.time.LocalTime;

public record SfarParametrosSnapshot(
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
        int diasItemOcioso
) {

    public static SfarParametrosSnapshot padrao() {
        return new SfarParametrosSnapshot(
                LocalTime.of(7, 30),
                LocalTime.of(12, 0),
                LocalTime.of(13, 0),
                LocalTime.of(16, 30),
                LocalTime.of(8, 30),
                LocalTime.of(15, 0),
                4,
                4,
                48,
                24,
                3,
                60,
                90
        );
    }
}
