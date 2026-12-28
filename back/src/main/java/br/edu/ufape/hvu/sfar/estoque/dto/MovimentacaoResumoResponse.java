package br.edu.ufape.hvu.sfar.estoque.dto;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import br.edu.ufape.hvu.sfar.estoque.domain.TipoMovimentacao;

public record MovimentacaoResumoResponse(
        long id,
        LocalDateTime dataHora,
        TipoMovimentacao tipoMovimentacao,
        long loteId,
        String numeroLote,
        long produtoId,
        String produtoCodigo,
        String produtoNome,
        String unidadeMedida,
        BigDecimal quantidade,
        BigDecimal saldoAnterior,
        BigDecimal saldoPosterior,
        String usuarioNome,
        String motivo,
        String observacao,
        Long referenciaId
) {
}
