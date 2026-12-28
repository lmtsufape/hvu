package br.edu.ufape.hvu.sfar.farmaceutico;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.util.Optional;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import br.edu.ufape.hvu.exception.DuplicateAccountException;
import br.edu.ufape.hvu.exception.ResourceNotFoundException;
import br.edu.ufape.hvu.sfar.farmaceutico.application.FarmaceuticoMapper;
import br.edu.ufape.hvu.sfar.farmaceutico.application.FarmaceuticoService;
import br.edu.ufape.hvu.sfar.farmaceutico.domain.Farmaceutico;
import br.edu.ufape.hvu.sfar.farmaceutico.domain.FarmaceuticoRepository;
import br.edu.ufape.hvu.sfar.farmaceutico.dto.AtualizarFarmaceuticoRequest;
import br.edu.ufape.hvu.sfar.farmaceutico.dto.CompletarPrimeiroAcessoFarmaceuticoRequest;
import br.edu.ufape.hvu.sfar.farmaceutico.dto.CriarFarmaceuticoRequest;
import br.edu.ufape.hvu.sfar.farmaceutico.dto.FarmaceuticoPerfilResponse;
import br.edu.ufape.hvu.sfar.shared.domain.SfarDomainException;
import br.edu.ufape.hvu.sfar.shared.integration.KeycloakFarmaciaPort;
import br.edu.ufape.hvu.sfar.shared.integration.UsuarioLookupPort;

@ExtendWith(MockitoExtension.class)
class FarmaceuticoServiceTest {

    @Mock
    private FarmaceuticoRepository repository;

    @Mock
    private KeycloakFarmaciaPort keycloakPort;

    @Mock
    private UsuarioLookupPort usuarioLookupPort;

    private FarmaceuticoService service;

    @BeforeEach
    void setUp() {
        service = new FarmaceuticoService(repository, new FarmaceuticoMapper(), keycloakPort, usuarioLookupPort);
    }

    @Test
    void deveCadastrarFarmaceuticoNoKeycloakENoBanco() {
        CriarFarmaceuticoRequest request = new CriarFarmaceuticoRequest(
                "Maria Farmacêutica",
                "maria@hvu.edu.br",
                "123.456.789-10",
                "(87) 99999-0000",
                "CRF-PE 54321",
                "senha123"
        );

        when(repository.existsByCrf("CRF-PE 54321")).thenReturn(false);
        when(repository.existsByEmailIgnoreCase("maria@hvu.edu.br")).thenReturn(false);
        when(repository.existsByCpf("123.456.789-10")).thenReturn(false);
        when(keycloakPort.criarUsuarioFarmaceutico("123.456.789-10", "maria@hvu.edu.br", "senha123"))
                .thenReturn("kc-uuid-99");
        when(repository.save(any(Farmaceutico.class))).thenAnswer(inv -> {
            Farmaceutico f = inv.getArgument(0);
            f.setId(10L);
            return f;
        });

        FarmaceuticoPerfilResponse response = service.cadastrar(request);

        assertThat(response.id()).isEqualTo(10L);
        assertThat(response.crf()).isEqualTo("CRF-PE 54321");
        verify(keycloakPort, never()).excluirUsuario(any());
    }

    @Test
    void deveExecutarRollbackNoKeycloakQuandoFalhaPersistenciaLocal() {
        CriarFarmaceuticoRequest request = new CriarFarmaceuticoRequest(
                "Maria Farmacêutica",
                "maria@hvu.edu.br",
                "123.456.789-10",
                null,
                "CRF-PE 54321",
                "senha123"
        );

        when(repository.existsByCrf("CRF-PE 54321")).thenReturn(false);
        when(repository.existsByEmailIgnoreCase("maria@hvu.edu.br")).thenReturn(false);
        when(repository.existsByCpf("123.456.789-10")).thenReturn(false);
        when(keycloakPort.criarUsuarioFarmaceutico("123.456.789-10", "maria@hvu.edu.br", "senha123"))
                .thenReturn("kc-uuid-rollback");
        when(repository.save(any(Farmaceutico.class))).thenThrow(new IllegalStateException("Erro simulado no banco"));

        assertThatThrownBy(() -> service.cadastrar(request))
                .isInstanceOf(IllegalStateException.class);

        verify(keycloakPort).excluirUsuario("kc-uuid-rollback");
    }

    @Test
    void deveRejeitarCrfDuplicadoSemChamarKeycloak() {
        CriarFarmaceuticoRequest request = new CriarFarmaceuticoRequest(
                "Maria", "maria@hvu.edu.br", "123.456.789-10", null, "CRF-PE 54321", "senha123"
        );
        when(repository.existsByCrf("CRF-PE 54321")).thenReturn(true);

        assertThatThrownBy(() -> service.cadastrar(request))
                .isInstanceOf(DuplicateAccountException.class);

        verify(keycloakPort, never()).criarUsuarioFarmaceutico(any(), any(), any());
    }

    @Test
    void deveLancarNotFoundQuandoPerfilNaoExisteParaUserId() {
        when(repository.findByUserId("inexistente")).thenReturn(Optional.empty());

        assertThatThrownBy(() -> service.buscarMeuPerfil("inexistente"))
                .isInstanceOf(ResourceNotFoundException.class);
    }

    @Test
    void deveRejeitarPrimeiroAcessoQuandoUserIdJaExisteEmOutroPerfilUsuario() {
        CompletarPrimeiroAcessoFarmaceuticoRequest request = new CompletarPrimeiroAcessoFarmaceuticoRequest(
                "João Tutor", "joao@hvu.edu.br", "111.222.333-44", null, "CRF-PE 77777"
        );
        when(repository.findByUserId("kc-tutor-existente")).thenReturn(Optional.empty());
        when(usuarioLookupPort.existePorUserId("kc-tutor-existente")).thenReturn(true);

        assertThatThrownBy(() -> service.completarPrimeiroAcesso("kc-tutor-existente", "joao@hvu.edu.br", request))
                .isInstanceOf(DuplicateAccountException.class);
        verify(repository, never()).save(any());
    }

    @Test
    void deveRejeitarCadastroQuandoCpfJaExisteEmOutroUsuarioSemChamarKeycloak() {
        CriarFarmaceuticoRequest request = new CriarFarmaceuticoRequest(
                "Maria", "nova@hvu.edu.br", "123.456.789-10", null, "CRF-PE 98765", "senha1234"
        );
        when(repository.existsByCrf("CRF-PE 98765")).thenReturn(false);
        when(repository.existsByEmailIgnoreCase("nova@hvu.edu.br")).thenReturn(false);
        when(usuarioLookupPort.existePorEmail("nova@hvu.edu.br")).thenReturn(false);
        when(repository.existsByCpf("123.456.789-10")).thenReturn(false);
        when(usuarioLookupPort.existePorCpf("123.456.789-10")).thenReturn(true);

        assertThatThrownBy(() -> service.cadastrar(request))
                .isInstanceOf(DuplicateAccountException.class);
        verify(keycloakPort, never()).criarUsuarioFarmaceutico(any(), any(), any());
    }

    @Test
    void deveValidarNomeEmailTelefoneECrfNaAtualizacaoDeFarmaceutico() {
        Farmaceutico existente = new Farmaceutico();
        existente.setId(5L);
        existente.setNome("Dra. Ana");
        existente.setEmail("ana@hvu.edu.br");
        existente.setCpf("529.982.247-25");
        existente.setCrf("CRF-PE 12345");
        existente.setUserId("kc-ana");
        existente.setAtivo(true);
        existente.setDeleted(false);

        when(repository.findById(5L)).thenReturn(Optional.of(existente));

        assertThatThrownBy(() -> service.atualizar(5L,
                new AtualizarFarmaceuticoRequest("Ana", "email-invalido", "(87) 99999-0000", "CRF-PE 12345")))
                .isInstanceOf(SfarDomainException.class)
                .hasMessageContaining("e-mail");

        assertThatThrownBy(() -> service.atualizar(5L,
                new AtualizarFarmaceuticoRequest("Ana Silva", "ana@hvu.edu.br", "1234", "CRF-PE 12345")))
                .isInstanceOf(SfarDomainException.class)
                .hasMessageContaining("telefone");

        assertThatThrownBy(() -> service.atualizar(5L,
                new AtualizarFarmaceuticoRequest("Ana Silva", "ana@hvu.edu.br", "(87) 99999-0000", "CRF-INV")))
                .isInstanceOf(SfarDomainException.class)
                .hasMessageContaining("CRF");

        assertThatThrownBy(() -> service.atualizar(5L,
                new AtualizarFarmaceuticoRequest("A1", "ana@hvu.edu.br", "(87) 99999-0000", "CRF-PE 12345")))
                .isInstanceOf(SfarDomainException.class)
                .hasMessageContaining("nome");
    }
}
