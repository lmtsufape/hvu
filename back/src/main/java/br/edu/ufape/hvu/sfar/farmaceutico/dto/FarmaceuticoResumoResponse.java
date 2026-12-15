package br.edu.ufape.hvu.sfar.farmaceutico.dto;

public record FarmaceuticoResumoResponse(
        long id,
        String nome,
        String email,
        String telefone,
        String crf,
        boolean ativo
) {
}
