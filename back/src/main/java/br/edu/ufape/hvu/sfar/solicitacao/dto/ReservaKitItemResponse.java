package br.edu.ufape.hvu.sfar.solicitacao.dto;

import java.time.LocalDate;
import java.time.LocalDateTime;

public record ReservaKitItemResponse(
        long id,
        long loteId,
        String numeroLote,
        LocalDate dataValidade,
        int quantidadeReservada,
        boolean ativa,
        LocalDateTime dataReserva,
        LocalDateTime liberadaEm,
        String farmaceuticoNome
) {
}
