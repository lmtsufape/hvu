package br.edu.ufape.hvu.sfar.fornecedor.dto;

public record FornecedorDetalheResponse(
        long id,
        String nome,
        String nomeFantasia,
        String cnpj,
        String contato,
        String email,
        boolean ativo
) {
}
