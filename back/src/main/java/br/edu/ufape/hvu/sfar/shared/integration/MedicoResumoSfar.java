package br.edu.ufape.hvu.sfar.shared.integration;

public record MedicoResumoSfar(
        long id,
        String userId,
        String nome,
        String crmv,
        String email
) {
}
