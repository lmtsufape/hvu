package br.edu.ufape.hvu.sfar.shared.integration;

import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.doThrow;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import br.edu.ufape.hvu.exception.DuplicateAccountException;
import br.edu.ufape.hvu.exception.types.auth.KeycloakAuthenticationException;
import br.edu.ufape.hvu.service.KeycloakServiceInterface;
import br.edu.ufape.hvu.sfar.shared.domain.SfarDomainException;

@ExtendWith(MockitoExtension.class)
class KeycloakFarmaciaAdapterTest {

    @Mock
    private KeycloakServiceInterface keycloakService;

    private KeycloakFarmaciaAdapter adapter;

    @BeforeEach
    void setUp() {
        adapter = new KeycloakFarmaciaAdapter(keycloakService);
    }

    @Test
    void deveTraduzirConflitoDoKeycloakParaDuplicateAccountExceptionENao401() {
        doThrow(new KeycloakAuthenticationException("Erro ao criar usuário (409 Conflict): User already exists"))
                .when(keycloakService)
                .createUser("12345678900", "dup@hvu.edu.br", "Senha1234", "medico");

        assertThatThrownBy(() -> adapter.criarUsuarioMedico("12345678900", "dup@hvu.edu.br", "Senha1234"))
                .isInstanceOf(DuplicateAccountException.class);
    }

    @Test
    void deveTraduzirFalhaDeCriacaoNoKeycloakParaSfarDomainExceptionENao401() {
        doThrow(new KeycloakAuthenticationException("Role farmaceutico não encontrada no realm"))
                .when(keycloakService)
                .createUser("12345678900", "farma@hvu.edu.br", "Senha1234", "farmaceutico");

        assertThatThrownBy(() -> adapter.criarUsuarioFarmaceutico("12345678900", "farma@hvu.edu.br", "Senha1234"))
                .isInstanceOf(SfarDomainException.class)
                .hasMessageContaining("provedor de autenticação");
    }
}
