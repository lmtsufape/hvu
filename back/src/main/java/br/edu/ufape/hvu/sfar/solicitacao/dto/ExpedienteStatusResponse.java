package br.edu.ufape.hvu.sfar.solicitacao.dto;

import java.time.LocalDateTime;

public record ExpedienteStatusResponse(
        boolean dentroExpediente,
        LocalDateTime agora,
        LocalDateTime proximoInicioExpediente
) {
}
