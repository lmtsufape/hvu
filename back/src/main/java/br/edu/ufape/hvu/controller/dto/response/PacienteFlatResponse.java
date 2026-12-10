package br.edu.ufape.hvu.controller.dto.response;

public record PacienteFlatResponse(
    Long animalId,
    String animalNome,
    String especieNome,
    String racaNome
) {}
