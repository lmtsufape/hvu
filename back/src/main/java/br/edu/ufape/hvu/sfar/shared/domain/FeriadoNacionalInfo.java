package br.edu.ufape.hvu.sfar.shared.domain;

import java.time.LocalDate;

public record FeriadoNacionalInfo(
        LocalDate data,
        String descricao,
        boolean fixoAnual
) {
}
