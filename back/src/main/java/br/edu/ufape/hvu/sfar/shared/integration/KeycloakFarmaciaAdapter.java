package br.edu.ufape.hvu.sfar.shared.integration;

import java.util.Locale;
import java.util.Optional;
import org.springframework.stereotype.Component;
import br.edu.ufape.hvu.exception.DuplicateAccountException;
import br.edu.ufape.hvu.exception.types.auth.KeycloakAuthenticationException;
import br.edu.ufape.hvu.service.KeycloakServiceInterface;
import br.edu.ufape.hvu.sfar.shared.domain.SfarDomainException;
import lombok.RequiredArgsConstructor;

@Component
@RequiredArgsConstructor
public class KeycloakFarmaciaAdapter implements KeycloakFarmaciaPort {

    private static final String ROLE_FARMACEUTICO = "farmaceutico";
    private static final String ROLE_MEDICO = "medico";

    private final KeycloakServiceInterface keycloakService;

    @Override
    public String criarUsuarioFarmaceutico(String username, String email, String senha) {
        return criarUsuarioComRole(username, email, senha, ROLE_FARMACEUTICO);
    }

    @Override
    public String criarUsuarioMedico(String username, String email, String senha) {
        return criarUsuarioComRole(username, email, senha, ROLE_MEDICO);
    }

    private String criarUsuarioComRole(String username, String email, String senha, String role) {
        try {
            keycloakService.createUser(username, email, senha, role);
            return keycloakService.getUserId(username);
        } catch (KeycloakAuthenticationException ex) {
            String msg = ex.getMessage() == null ? "" : ex.getMessage().toLowerCase(Locale.ROOT);
            if (msg.contains("409")
                    || msg.contains("conflict")
                    || msg.contains("already exists")
                    || msg.contains("já existe")
                    || msg.contains("duplic")) {
                throw new DuplicateAccountException("usuário", "e-mail ou CPF no provedor de autenticação");
            }
            throw new SfarDomainException(
                    "Não foi possível criar a conta no provedor de autenticação: " + ex.getMessage());
        }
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
    public void alterarStatusUsuario(String userId, boolean ativo) {
        if (userId != null && !userId.isBlank()) {
            keycloakService.setUserEnabled(userId, ativo);
        }
    }

    @Override
    public void redefinirSenhaUsuario(String userId, String novaSenha) {
        if (userId == null || userId.isBlank()) {
            throw new SfarDomainException("Usuário não possui vínculo válido no provedor de autenticação.");
        }
        keycloakService.resetUserPassword(userId, novaSenha);
    }

    @Override
    public void validarSenhaAtual(String identificador, String senhaAtual) {
        try {
            keycloakService.login(identificador, senhaAtual);
        } catch (KeycloakAuthenticationException ex) {
            throw new SfarDomainException("A senha atual informada está incorreta.");
        }
    }

    @Override
    public void excluirUsuario(String userId) {
        keycloakService.deleteUser(userId);
    }
}
