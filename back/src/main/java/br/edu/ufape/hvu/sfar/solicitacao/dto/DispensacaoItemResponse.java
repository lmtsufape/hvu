package br.edu.ufape.hvu.sfar.solicitacao.dto;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;

public record DispensacaoItemResponse(
        long id,
        long loteId,
        String numeroLote,
        LocalDate dataValidade,
        BigDecimal quantidadeDispensada,
        LocalDateTime dataDispensacao,
        String numeroReceituario,
        String farmaceuticoNome,
        boolean estornada,
        BigDecimal conteudoPorUnidadeLote,
        String unidadeConteudoLote
) {
}
