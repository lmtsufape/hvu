package br.edu.ufape.hvu.sfar.shared.integration;

public record AnimalResumoSfar(
        long id,
        String nome,
        String codigoProntuario,
        String especieNome,
        String racaNome
) {
}
