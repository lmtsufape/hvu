package br.edu.ufape.hvu.sfar.shared.integration;

import java.util.Optional;

public interface KeycloakFarmaciaPort {
    String criarUsuarioFarmaceutico(String username, String email, String senha);

    Optional<String> buscarUserIdPorIdentificador(String identificador);

    void atualizarEmail(String userId, String email);

    void excluirUsuario(String userId);
}
