package br.edu.ufape.hvu.sfar.relatorio.dto;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import br.edu.ufape.hvu.sfar.solicitacao.domain.DestinacaoItem;

public record RelatorioDevolucaoItemResponse(
        long id,
        LocalDateTime dataRegistro,
        long solicitacaoId,
        String numeroProtocolo,
        String medicoNome,
        String setor,
        String produtoCodigo,
        String produtoNome,
        String numeroLote,
        DestinacaoItem destinacao,
        BigDecimal quantidade,
        String numeroReceituario,
        String justificativa,
        boolean reintegradoAoEstoque,
        boolean regularizadoNoPrazo,
        String farmaceuticoNome,
        String unidadeMedida
) {
}
