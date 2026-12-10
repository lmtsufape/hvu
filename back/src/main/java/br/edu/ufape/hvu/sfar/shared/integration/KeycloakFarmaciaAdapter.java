package br.edu.ufape.hvu.sfar.shared.integration;

import java.util.Optional;
import org.springframework.stereotype.Component;
import br.edu.ufape.hvu.service.KeycloakServiceInterface;
import lombok.RequiredArgsConstructor;

@Component
@RequiredArgsConstructor
public class KeycloakFarmaciaAdapter implements KeycloakFarmaciaPort {

    private static final String ROLE_FARMACEUTICO = "farmaceutico";

    private final KeycloakServiceInterface keycloakService;

    @Override
    public String criarUsuarioFarmaceutico(String username, String email, String senha) {
        keycloakService.createUser(username, email, senha, ROLE_FARMACEUTICO);
        return keycloakService.getUserId(username);
    }

    @Override
    public Optional<String> buscarUserIdPorIdentificador(String identificador) {
        if (identificador == null || identificador.isBlank()) {
            return Optional.empty();
        }
        try {
            String userId = keycloakService.getUserId(identificador);
            return Optional.ofNullable(userId);
        } catch (IndexOutOfBoundsException ex) {
            return Optional.empty();
        }
    }

    @Override
    public void atualizarEmail(String userId, String email) {
        keycloakService.updateUser(userId, email);
    }

    @Override
    public void excluirUsuario(String userId) {
        keycloakService.deleteUser(userId);
    }
}
