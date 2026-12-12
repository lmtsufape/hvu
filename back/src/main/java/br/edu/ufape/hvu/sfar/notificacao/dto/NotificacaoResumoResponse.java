package br.edu.ufape.hvu.sfar.notificacao.dto;

import java.time.LocalDateTime;
import br.edu.ufape.hvu.sfar.notificacao.domain.TipoReferenciaNotificacao;

public record NotificacaoResumoResponse(
        long id,
        LocalDateTime dataCriacao,
        String titulo,
        String mensagem,
        boolean lida,
        LocalDateTime lidaEm,
        TipoReferenciaNotificacao tipoReferencia,
        Long referenciaId
) {
}
