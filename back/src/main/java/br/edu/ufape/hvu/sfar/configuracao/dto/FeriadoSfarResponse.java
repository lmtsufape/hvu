package br.edu.ufape.hvu.sfar.configuracao.dto;

import java.time.LocalDate;

public record FeriadoSfarResponse(
        Long id,
        LocalDate data,
        LocalDate dataFim,
        String descricao,
        boolean recorrenteAnual,
        boolean nacionalAutomatico
) {
}
