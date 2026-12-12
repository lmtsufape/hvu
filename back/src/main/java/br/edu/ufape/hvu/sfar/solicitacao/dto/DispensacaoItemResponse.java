package br.edu.ufape.hvu.sfar.solicitacao.dto;

import java.time.LocalDate;
import java.time.LocalDateTime;

public record DispensacaoItemResponse(
        long id,
        long loteId,
        String numeroLote,
        LocalDate dataValidade,
        int quantidadeDispensada,
        LocalDateTime dataDispensacao,
        String numeroReceituario,
        String farmaceuticoNome,
        boolean estornada
) {
}
