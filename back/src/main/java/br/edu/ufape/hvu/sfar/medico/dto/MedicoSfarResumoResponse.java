package br.edu.ufape.hvu.sfar.medico.dto;

public record MedicoSfarResumoResponse(
        long id,
        String nome,
        String email,
        String cpf,
        String telefone,
        String crmv,
        boolean somenteFarmacia
) {
}
