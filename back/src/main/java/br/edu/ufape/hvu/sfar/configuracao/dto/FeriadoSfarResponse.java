package br.edu.ufape.hvu.sfar.configuracao.dto;

import java.time.LocalDate;

public record FeriadoSfarResponse(
        Long id,
        LocalDate data,
        String descricao,
        boolean recorrenteAnual,
        boolean nacionalAutomatico
) {
}
