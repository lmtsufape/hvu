package br.edu.ufape.hvu.sfar.estoque.dto;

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
        int quantidade,
        int saldoAnterior,
        int saldoPosterior,
        String usuarioNome,
        String motivo,
        String observacao,
        Long referenciaId
) {
}
