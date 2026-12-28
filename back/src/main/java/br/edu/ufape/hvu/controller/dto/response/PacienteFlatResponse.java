package br.edu.ufape.hvu.controller.dto.response;

public record PacienteFlatResponse(
    Long animalId,
    String animalNome,
    String especieNome,
    String racaNome,
    String codigoProntuario,
    String tutorNome
) {
    public PacienteFlatResponse(Long animalId, String animalNome, String especieNome, String racaNome) {
        this(animalId, animalNome, especieNome, racaNome, null, null);
    }
}
