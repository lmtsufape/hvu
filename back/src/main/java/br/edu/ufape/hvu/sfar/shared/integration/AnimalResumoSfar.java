package br.edu.ufape.hvu.sfar.shared.integration;

import java.time.LocalDate;

public record AnimalResumoSfar(
        long id,
        String nome,
        String codigoProntuario,
        String especieNome,
        String racaNome,
        Double peso,
        String sexo,
        LocalDate dataNascimento,
        Boolean castrado,
        String alergias,
        String tipo,
        String origemAnimal
) {
    public AnimalResumoSfar(
            long id,
            String nome,
            String codigoProntuario,
            String especieNome,
            String racaNome) {
        this(id, nome, codigoProntuario, especieNome, racaNome, null, null, null, null, null, null, null);
    }
}
