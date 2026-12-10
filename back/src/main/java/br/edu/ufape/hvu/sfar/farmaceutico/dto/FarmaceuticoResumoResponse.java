package br.edu.ufape.hvu.sfar.farmaceutico.dto;

public record FarmaceuticoResumoResponse(
        long id,
        String nome,
        String email,
        String crf
) {
}
