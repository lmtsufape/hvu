package br.edu.ufape.hvu.sfar.farmaceutico;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.util.Optional;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.boot.DefaultApplicationArguments;
import br.edu.ufape.hvu.sfar.farmaceutico.application.FarmaceuticoBootstrapProperties;
import br.edu.ufape.hvu.sfar.farmaceutico.application.FarmaceuticoBootstrapRunner;
import br.edu.ufape.hvu.sfar.farmaceutico.domain.Farmaceutico;
import br.edu.ufape.hvu.sfar.farmaceutico.domain.FarmaceuticoRepository;
import br.edu.ufape.hvu.sfar.shared.integration.KeycloakFarmaciaPort;

@ExtendWith(MockitoExtension.class)
class FarmaceuticoBootstrapRunnerTest {

    @Mock
    private FarmaceuticoRepository repository;

    @Mock
    private KeycloakFarmaciaPort keycloakPort;

    private FarmaceuticoBootstrapProperties properties;
    private FarmaceuticoBootstrapRunner runner;

    @BeforeEach
    void setUp() {
        properties = new FarmaceuticoBootstrapProperties();
        runner = new FarmaceuticoBootstrapRunner(properties, repository, keycloakPort);
    }

    @Test
    void naoDeveExecutarQuandoPropriedadesNaoEstiveremConfiguradas() {
        runner.run(new DefaultApplicationArguments());

        verify(repository, never()).count();
        verify(keycloakPort, never()).criarUsuarioFarmaceutico(any(), any(), any());
    }

    @Test
    void naoDeveExecutarQuandoJaExisteFarmaceuticoCadastrado() {
        configurarPropriedades();
        when(repository.count()).thenReturn(1L);

        runner.run(new DefaultApplicationArguments());

        verify(keycloakPort, never()).criarUsuarioFarmaceutico(any(), any(), any());
        verify(repository, never()).save(any());
    }

    @Test
    void deveProvisionarPrimeiroFarmaceuticoNoKeycloakENoBanco() {
        configurarPropriedades();
        when(repository.count()).thenReturn(0L);
        when(keycloakPort.buscarUserIdPorIdentificador("farma@hvu.edu.br")).thenReturn(Optional.empty());
        when(keycloakPort.buscarUserIdPorIdentificador("111.222.333-44")).thenReturn(Optional.empty());
        when(keycloakPort.criarUsuarioFarmaceutico("111.222.333-44", "farma@hvu.edu.br", "Senh@123"))
                .thenReturn("kc-bootstrap-1");

        runner.run(new DefaultApplicationArguments());

        ArgumentCaptor<Farmaceutico> captor = ArgumentCaptor.forClass(Farmaceutico.class);
        verify(repository).save(captor.capture());
        assertThat(captor.getValue().getUserId()).isEqualTo("kc-bootstrap-1");
        assertThat(captor.getValue().getCrf()).isEqualTo("CRF-PE 00001");
        assertThat(captor.getValue().getEmail()).isEqualTo("farma@hvu.edu.br");
    }

    @Test
    void deveReaproveitarUsuarioJaExistenteNoKeycloakSemDuplicar() {
        configurarPropriedades();
        when(repository.count()).thenReturn(0L);
        when(keycloakPort.buscarUserIdPorIdentificador("farma@hvu.edu.br"))
                .thenReturn(Optional.of("kc-existente-77"));

        runner.run(new DefaultApplicationArguments());

        verify(keycloakPort, never()).criarUsuarioFarmaceutico(any(), any(), any());
        ArgumentCaptor<Farmaceutico> captor = ArgumentCaptor.forClass(Farmaceutico.class);
        verify(repository).save(captor.capture());
        assertThat(captor.getValue().getUserId()).isEqualTo("kc-existente-77");
    }

    private void configurarPropriedades() {
        properties.setNome("Farmacêutico Chefe");
        properties.setEmail("FARMA@HVU.EDU.BR");
        properties.setCpf("111.222.333-44");
        properties.setTelefone("(87) 3761-0000");
        properties.setCrf("crf-pe 00001");
        properties.setSenha("Senh@123");
    }
}
