package br.edu.ufape.hvu.sfar.configuracao.dto;

import java.time.LocalDateTime;

public record ExecucaoRotinasResponse(
        int lotesMarcadosVencidos,
        int alertasValidadeGerados,
        int alertasEstoqueBaixoGerados,
        int solicitacoesExpiradas,
        int kitsAtrasadosNotificados,
        int contingenciasVencidasNotificadas,
        LocalDateTime executadoEm
) {
}
