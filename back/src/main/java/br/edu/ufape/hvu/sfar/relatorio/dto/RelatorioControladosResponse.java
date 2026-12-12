package br.edu.ufape.hvu.sfar.relatorio.dto;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;

public record RelatorioControladosResponse(
        long totalRegistros,
        long totalEntradas,
        long totalDispensacoes,
        long totalDevolucoesReintegradas,
        long totalDescartesOuPerdas,
        List<ExtratoControladoItem> registros
) {
    public record ExtratoControladoItem(
            LocalDateTime dataHora,
            String tipoEvento,
            String produtoCodigo,
            String produtoNome,
            String numeroLote,
            LocalDate dataValidade,
            int quantidade,
            String numeroReceituario,
            String protocolo,
            String medicoNome,
            String medicoCrmv,
            String pacienteNome,
            String pacienteProntuario,
            String responsavelFarmacia,
            String observacao
    ) {
    }
}
