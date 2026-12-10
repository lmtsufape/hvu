package br.edu.ufape.hvu.sfar.estoque.dto;

import java.time.LocalDateTime;

public record AcessoFisicoResumoResponse(
        long id,
        String nomeVisitante,
        String cpf,
        LocalDateTime dataHoraEntrada,
        LocalDateTime dataHoraSaida,
        String finalidade,
        String acompanhante,
        String farmaceuticoNome,
        String observacao
) {
}
