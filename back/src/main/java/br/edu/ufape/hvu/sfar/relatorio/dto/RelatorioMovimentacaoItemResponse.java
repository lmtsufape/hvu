package br.edu.ufape.hvu.sfar.relatorio.dto;

import java.time.LocalDateTime;
import br.edu.ufape.hvu.sfar.estoque.domain.TipoMovimentacao;

public record RelatorioMovimentacaoItemResponse(
        long id,
        LocalDateTime dataHora,
        TipoMovimentacao tipoMovimentacao,
        long produtoId,
        String produtoCodigo,
        String produtoNome,
        boolean controleEspecial,
        String numeroLote,
        int quantidade,
        int saldoAnterior,
        int saldoPosterior,
        String motivo,
        String usuarioNome,
        Long referenciaId
) {
}
