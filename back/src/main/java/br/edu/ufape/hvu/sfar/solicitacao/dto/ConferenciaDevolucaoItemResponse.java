package br.edu.ufape.hvu.sfar.solicitacao.dto;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import br.edu.ufape.hvu.sfar.solicitacao.domain.DestinacaoItem;

public record ConferenciaDevolucaoItemResponse(
        long id,
        long itemSolicitacaoId,
        String produtoCodigo,
        String produtoNome,
        long loteId,
        String numeroLote,
        LocalDate dataValidade,
        DestinacaoItem destinacao,
        BigDecimal quantidade,
        String numeroReceituario,
        String justificativa,
        boolean reintegradoAoEstoque,
        boolean regularizadoNoPrazo,
        String observacao,
        String farmaceuticoNome,
        LocalDateTime dataRegistro,
        String unidadeMedida
) {
}
