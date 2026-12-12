package br.edu.ufape.hvu.sfar.solicitacao.dto;

import java.time.LocalDateTime;
import br.edu.ufape.hvu.sfar.solicitacao.domain.StatusSolicitacao;

public record HistoricoSolicitacaoItemResponse(
        long id,
        LocalDateTime dataHora,
        StatusSolicitacao statusAnterior,
        StatusSolicitacao statusNovo,
        String usuarioNome,
        String descricao
) {
}
