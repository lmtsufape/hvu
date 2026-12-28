package br.edu.ufape.hvu.sfar.relatorio.dto;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;

public record RelatorioControladosResponse(
        long totalRegistros,
        BigDecimal totalEntradas,
        BigDecimal totalDispensacoes,
        BigDecimal totalDevolucoesReintegradas,
        BigDecimal totalDescartesOuPerdas,
        List<ExtratoControladoItem> registros
) {
    public record ExtratoControladoItem(
            LocalDateTime dataHora,
            String tipoEvento,
            String produtoCodigo,
            String produtoNome,
            String numeroLote,
            LocalDate dataValidade,
            BigDecimal quantidade,
            String numeroReceituario,
            String protocolo,
            String medicoNome,
            String medicoCrmv,
            String pacienteNome,
            String pacienteProntuario,
            String responsavelFarmacia,
            String observacao,
            String unidadeMedida
    ) {
    }
}
