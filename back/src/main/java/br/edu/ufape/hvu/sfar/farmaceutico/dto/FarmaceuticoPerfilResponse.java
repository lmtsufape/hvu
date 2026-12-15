package br.edu.ufape.hvu.sfar.farmaceutico.dto;

public record FarmaceuticoPerfilResponse(
        long id,
        String nome,
        String email,
        String cpf,
        String telefone,
        String crf,
        boolean ativo
) {
}
