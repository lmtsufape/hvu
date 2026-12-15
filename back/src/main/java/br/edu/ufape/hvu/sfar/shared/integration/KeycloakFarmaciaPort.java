package br.edu.ufape.hvu.sfar.shared.integration;

import java.util.Optional;

public interface KeycloakFarmaciaPort {
    String criarUsuarioFarmaceutico(String username, String email, String senha);

    String criarUsuarioMedico(String username, String email, String senha);

    Optional<String> buscarUserIdPorIdentificador(String identificador);

    void atualizarEmail(String userId, String email);

    void alterarStatusUsuario(String userId, boolean ativo);

    void redefinirSenhaUsuario(String userId, String novaSenha);

    void validarSenhaAtual(String identificador, String senhaAtual);

    void excluirUsuario(String userId);
}
