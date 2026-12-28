package br.edu.ufape.hvu.sfar.farmaceutico;

import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.jwt;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.patch;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.test.context.support.WithMockUser;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;
import org.testcontainers.containers.PostgreSQLContainer;
import org.testcontainers.junit.jupiter.Container;
import org.testcontainers.junit.jupiter.Testcontainers;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import br.edu.ufape.hvu.sfar.farmaceutico.domain.Farmaceutico;
import br.edu.ufape.hvu.sfar.farmaceutico.domain.FarmaceuticoRepository;
import br.edu.ufape.hvu.sfar.farmaceutico.dto.AlterarStatusFarmaceuticoRequest;
import br.edu.ufape.hvu.sfar.farmaceutico.dto.AtualizarFarmaceuticoRequest;
import br.edu.ufape.hvu.sfar.farmaceutico.dto.CompletarPrimeiroAcessoFarmaceuticoRequest;
import br.edu.ufape.hvu.sfar.farmaceutico.dto.CriarFarmaceuticoRequest;
import br.edu.ufape.hvu.sfar.shared.domain.SfarDomainException;
import br.edu.ufape.hvu.sfar.shared.dto.AlterarPropriaSenhaRequest;
import br.edu.ufape.hvu.sfar.shared.dto.RedefinirSenhaRequest;
import br.edu.ufape.hvu.sfar.shared.integration.KeycloakFarmaciaPort;

@ActiveProfiles("test")
@Testcontainers
@SpringBootTest
@AutoConfigureMockMvc
class FarmaceuticoIntegrationTest {

    @Container
    static PostgreSQLContainer<?> postgres = new PostgreSQLContainer<>("postgres:16.0")
            .withDatabaseName("hvu_test")
            .withUsername("postgres")
            .withPassword("password")
            .withUrlParam("stringtype", "unspecified");

    @DynamicPropertySource
    static void datasourceProperties(DynamicPropertyRegistry registry) {
        registry.add("spring.datasource.url", postgres::getJdbcUrl);
        registry.add("spring.datasource.username", postgres::getUsername);
        registry.add("spring.datasource.password", postgres::getPassword);
    }

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ObjectMapper objectMapper;

    @Autowired
    private FarmaceuticoRepository farmaceuticoRepository;

    @MockitoBean
    private KeycloakFarmaciaPort keycloakFarmaciaPort;

    @BeforeEach
    void limparBanco() {
        farmaceuticoRepository.deleteAll();
    }

    @Test
    @WithMockUser(roles = "FARMACEUTICO")
    void farmaceuticoDeveCadastrarListarEAtualizarOutroFarmaceutico() throws Exception {
        when(keycloakFarmaciaPort.criarUsuarioFarmaceutico(anyString(), anyString(), anyString()))
                .thenReturn("kc-farma-001");

        CriarFarmaceuticoRequest request = new CriarFarmaceuticoRequest(
                "Carlos Farmacêutico",
                "carlos@hvu.edu.br",
                "123.456.789-01",
                "(87) 98888-7777",
                "CRF-PE 77889",
                "senha123"
        );

        MvcResult created = mockMvc.perform(post("/api/v1/sfar/farmaceuticos")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.id").isNumber())
                .andExpect(jsonPath("$.nome").value("Carlos Farmacêutico"))
                .andExpect(jsonPath("$.crf").value("CRF-PE 77889"))
                .andReturn();

        JsonNode json = objectMapper.readTree(created.getResponse().getContentAsString());
        long id = json.get("id").asLong();

        mockMvc.perform(get("/api/v1/sfar/farmaceuticos"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(1));

        AtualizarFarmaceuticoRequest updateReq = new AtualizarFarmaceuticoRequest(
                "Carlos Silva",
                "carlos.silva@hvu.edu.br",
                "(87) 97777-6666",
                "CRF-PE 77890"
        );

        mockMvc.perform(patch("/api/v1/sfar/farmaceuticos/{id}", id)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(updateReq)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.nome").value("Carlos Silva"))
                .andExpect(jsonPath("$.crf").value("CRF-PE 77890"));
    }

    @Test
    void deveRetornarMeuPerfilUsandoSubjectDoJwt() throws Exception {
        Farmaceutico farma = new Farmaceutico();
        farma.setNome("Dra. Helena");
        farma.setEmail("helena@hvu.edu.br");
        farma.setCpf("999.888.777-66");
        farma.setCrf("CRF-PE 10203");
        farma.setUserId("sub-helena-123");
        farma.setDeleted(false);
        farmaceuticoRepository.save(farma);

        mockMvc.perform(get("/api/v1/sfar/farmaceuticos/me")
                        .with(jwt()
                                .jwt(j -> j.subject("sub-helena-123"))
                                .authorities(new SimpleGrantedAuthority("ROLE_FARMACEUTICO"))))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.nome").value("Dra. Helena"))
                .andExpect(jsonPath("$.crf").value("CRF-PE 10203"));
    }

    @Test
    @WithMockUser(roles = "SECRETARIO")
    void secretarioNaoDeveAcessarEndpointsDeFarmaceutico() throws Exception {
        mockMvc.perform(get("/api/v1/sfar/farmaceuticos"))
                .andExpect(status().isForbidden());
    }

    @Test
    @WithMockUser(roles = "MEDICO")
    void medicoNaoDeveAcessarEndpointsDeGestaoDeFarmaceutico() throws Exception {
        mockMvc.perform(get("/api/v1/sfar/farmaceuticos"))
                .andExpect(status().isForbidden());
    }

    @Test
    @WithMockUser(roles = "TUTOR")
    void tutorNaoDeveAcessarEndpointsDeFarmaceutico() throws Exception {
        mockMvc.perform(get("/api/v1/sfar/farmaceuticos"))
                .andExpect(status().isForbidden());
    }

    @Test
    @WithMockUser(roles = "PATOLOGISTA")
    void patologistaNaoDeveAcessarEndpointsDeFarmaceutico() throws Exception {
        mockMvc.perform(get("/api/v1/sfar/farmaceuticos"))
                .andExpect(status().isForbidden());
    }

    @Test
    @WithMockUser(roles = "ADMIN_LAPA")
    void adminLapaNaoDeveAcessarEndpointsDeFarmaceutico() throws Exception {
        mockMvc.perform(get("/api/v1/sfar/farmaceuticos"))
                .andExpect(status().isForbidden());
    }

    @Test
    @WithMockUser(roles = "FARMACEUTICO")
    void deveRejeitarCampoDesconhecidoCrfDuplicadoEIdInexistente() throws Exception {
        String payloadCampoExtra = """
                {
                  "nome": "Teste",
                  "email": "teste@hvu.edu.br",
                  "cpf": "111.222.333-44",
                  "crf": "CRF-PE 99999",
                  "senha": "password",
                  "id": 999
                }
                """;
        mockMvc.perform(post("/api/v1/sfar/farmaceuticos")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(payloadCampoExtra))
                .andExpect(status().isBadRequest());

        Farmaceutico existente = new Farmaceutico();
        existente.setNome("Dra. Clara");
        existente.setEmail("clara@hvu.edu.br");
        existente.setCpf("111.222.333-44");
        existente.setCrf("CRF-PE 55555");
        existente.setUserId("sub-clara-555");
        existente.setDeleted(false);
        farmaceuticoRepository.save(existente);

        CriarFarmaceuticoRequest duplicado = new CriarFarmaceuticoRequest(
                "Outro", "outro@hvu.edu.br", "555.666.777-88", null, "CRF-PE 55555", "senha123"
        );
        mockMvc.perform(post("/api/v1/sfar/farmaceuticos")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(duplicado)))
                .andExpect(status().isConflict());

        mockMvc.perform(get("/api/v1/sfar/farmaceuticos/{id}", 999999L))
                .andExpect(status().isNotFound());
    }

    @Test
    void deveCompletarPrimeiroAcessoAutenticadoPeloKeycloakEBloquearRepeticaoEOutrosPerfis() throws Exception {
        CompletarPrimeiroAcessoFarmaceuticoRequest req = new CompletarPrimeiroAcessoFarmaceuticoRequest(
                "Farmacêutico Primeiro Acesso",
                "outro-email@ignorado.com",
                "746.609.228-47",
                "(79) 98248-9556",
                "CRF-PE 99999"
        );

        // Sem autenticação -> 401
        mockMvc.perform(post("/api/v1/sfar/farmaceuticos/primeiro-acesso")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(req)))
                .andExpect(status().isUnauthorized());

        // Outro perfil (MEDICO / SECRETARIO) -> 403
        mockMvc.perform(post("/api/v1/sfar/farmaceuticos/primeiro-acesso")
                        .with(jwt().jwt(j -> j.subject("sub-med-1"))
                                .authorities(new SimpleGrantedAuthority("ROLE_MEDICO")))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(req)))
                .andExpect(status().isForbidden());

        mockMvc.perform(post("/api/v1/sfar/farmaceuticos/primeiro-acesso")
                        .with(jwt().jwt(j -> j.subject("sub-sec-1"))
                                .authorities(new SimpleGrantedAuthority("ROLE_SECRETARIO")))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(req)))
                .andExpect(status().isForbidden());

        // Autenticado com ROLE_FARMACEUTICO no Keycloak -> 201 usando sub e email do JWT
        var jwtFarma = jwt().jwt(j -> j.subject("kc-sub-primeiro-farma").claim("email", "farmaceutico@gmail.com"))
                .authorities(new SimpleGrantedAuthority("ROLE_FARMACEUTICO"));

        mockMvc.perform(get("/api/v1/sfar/farmaceuticos/me").with(jwtFarma))
                .andExpect(status().isNotFound());

        mockMvc.perform(post("/api/v1/sfar/farmaceuticos/primeiro-acesso")
                        .with(jwtFarma)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(req)))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.email").value("farmaceutico@gmail.com"))
                .andExpect(jsonPath("$.crf").value("CRF-PE 99999"));

        // GET /me agora funciona
        mockMvc.perform(get("/api/v1/sfar/farmaceuticos/me").with(jwtFarma))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.nome").value("Farmacêutico Primeiro Acesso"));

        // Segunda chamada pelo mesmo usuário -> 409 Conflict
        mockMvc.perform(post("/api/v1/sfar/farmaceuticos/primeiro-acesso")
                        .with(jwtFarma)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(req)))
                .andExpect(status().isConflict());
    }

    @Test
    void deveGerenciarStatusERedefinirSenhasBloqueandoAutoinativacao() throws Exception {
        Farmaceutico farma1 = new Farmaceutico();
        farma1.setNome("Dra. Helena");
        farma1.setEmail("helena@hvu.edu.br");
        farma1.setCpf("111.111.111-11");
        farma1.setCrf("CRF-PE 11111");
        farma1.setUserId("sub-helena");
        farma1.setDeleted(false);
        farma1.setAtivo(true);
        farma1 = farmaceuticoRepository.save(farma1);

        Farmaceutico farma2 = new Farmaceutico();
        farma2.setNome("Dr. Ricardo");
        farma2.setEmail("ricardo@hvu.edu.br");
        farma2.setCpf("222.222.222-22");
        farma2.setCrf("CRF-PE 22222");
        farma2.setUserId("sub-ricardo");
        farma2.setDeleted(false);
        farma2.setAtivo(true);
        farma2 = farmaceuticoRepository.save(farma2);

        var jwtHelena = jwt().jwt(j -> j.subject("sub-helena").claim("email", "helena@hvu.edu.br"))
                .authorities(new SimpleGrantedAuthority("ROLE_FARMACEUTICO"));

        // Bloqueia autoinativação
        mockMvc.perform(patch("/api/v1/sfar/farmaceuticos/{id}/ativo", farma1.getId())
                        .with(jwtHelena)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(new AlterarStatusFarmaceuticoRequest(false))))
                .andExpect(status().isBadRequest());

        // Inativa colega com sucesso e sincroniza Keycloak
        mockMvc.perform(patch("/api/v1/sfar/farmaceuticos/{id}/ativo", farma2.getId())
                        .with(jwtHelena)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(new AlterarStatusFarmaceuticoRequest(false))))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.ativo").value(false));
        verify(keycloakFarmaciaPort).alterarStatusUsuario("sub-ricardo", false);

        // Farmacêutico inativado é bloqueado imediatamente (403) mesmo com JWT ainda vigente
        var jwtRicardoInativo = jwt().jwt(j -> j.subject("sub-ricardo").claim("email", "ricardo@hvu.edu.br"))
                .authorities(new SimpleGrantedAuthority("ROLE_FARMACEUTICO"));
        mockMvc.perform(get("/api/v1/sfar/farmaceuticos").with(jwtRicardoInativo))
                .andExpect(status().isForbidden());
        mockMvc.perform(get("/api/v1/sfar/produtos").with(jwtRicardoInativo))
                .andExpect(status().isForbidden());

        // Impede inativar o último farmacêutico ativo (mesmo por outra sessão)
        var jwtOutro = jwt().jwt(j -> j.subject("sub-outro-admin").claim("email", "outro@hvu.edu.br"))
                .authorities(new SimpleGrantedAuthority("ROLE_FARMACEUTICO"));
        mockMvc.perform(patch("/api/v1/sfar/farmaceuticos/{id}/ativo", farma1.getId())
                        .with(jwtOutro)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(new AlterarStatusFarmaceuticoRequest(false))))
                .andExpect(status().isBadRequest());

        // Reativa colega
        mockMvc.perform(patch("/api/v1/sfar/farmaceuticos/{id}/ativo", farma2.getId())
                        .with(jwtHelena)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(new AlterarStatusFarmaceuticoRequest(true))))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.ativo").value(true));

        // Redefinição direta de senha de colega
        mockMvc.perform(post("/api/v1/sfar/farmaceuticos/{id}/redefinir-senha", farma2.getId())
                        .with(jwtHelena)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(new RedefinirSenhaRequest("NovaSenhaFarma123"))))
                .andExpect(status().isNoContent());
        verify(keycloakFarmaciaPort).redefinirSenhaUsuario("sub-ricardo", "NovaSenhaFarma123");

        // Alterar própria senha prioriza e-mail atual do banco mesmo com claim email antigo no JWT
        var jwtHelenaEmailAntigo = jwt()
                .jwt(j -> j.subject("sub-helena").claim("email", "antigo@hvu.edu.br"))
                .authorities(new SimpleGrantedAuthority("ROLE_FARMACEUTICO"));
        mockMvc.perform(post("/api/v1/sfar/conta/alterar-senha")
                        .with(jwtHelenaEmailAntigo)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(new AlterarPropriaSenhaRequest("SenhaAtual123", "NovaPropria456"))))
                .andExpect(status().isNoContent());
        verify(keycloakFarmaciaPort).validarSenhaAtual("helena@hvu.edu.br", "SenhaAtual123");
        verify(keycloakFarmaciaPort).redefinirSenhaUsuario("sub-helena", "NovaPropria456");

        // Rejeita senha atual incorreta (400)
        doThrow(new SfarDomainException("A senha atual informada está incorreta."))
                .when(keycloakFarmaciaPort).validarSenhaAtual("helena@hvu.edu.br", "Errada123");
        mockMvc.perform(post("/api/v1/sfar/conta/alterar-senha")
                        .with(jwtHelena)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(new AlterarPropriaSenhaRequest("Errada123", "OutraNova789"))))
                .andExpect(status().isBadRequest());

        // Secretário não acessa alteração de senha SFAR
        mockMvc.perform(post("/api/v1/sfar/conta/alterar-senha")
                        .with(jwt().jwt(j -> j.subject("sub-sec")).authorities(new SimpleGrantedAuthority("ROLE_SECRETARIO")))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(new AlterarPropriaSenhaRequest("Atual123", "Nova12345"))))
                .andExpect(status().isForbidden());
    }

    @Test
    @WithMockUser(roles = "FARMACEUTICO")
    void deveRejeitarSenhaMenorQue8CaracteresEDadosInvalidosNaEdicao() throws Exception {
        CriarFarmaceuticoRequest senhaCurta = new CriarFarmaceuticoRequest(
                "João Farmacêutico",
                "joao.farma@hvu.edu.br",
                "529.982.247-25",
                "(87) 98888-7777",
                "CRF-PE 88123",
                "1234567"
        );
        mockMvc.perform(post("/api/v1/sfar/farmaceuticos")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(senhaCurta)))
                .andExpect(status().isBadRequest());

        Farmaceutico existente = new Farmaceutico();
        existente.setNome("Dra. Bia");
        existente.setEmail("bia@hvu.edu.br");
        existente.setCpf("529.982.247-25");
        existente.setCrf("CRF-PE 33333");
        existente.setUserId("sub-bia-333");
        existente.setAtivo(true);
        existente.setDeleted(false);
        existente = farmaceuticoRepository.save(existente);

        AtualizarFarmaceuticoRequest telefoneInvalido = new AtualizarFarmaceuticoRequest(
                "Dra. Bia Silva", "bia@hvu.edu.br", "999", "CRF-PE 33333");
        mockMvc.perform(patch("/api/v1/sfar/farmaceuticos/{id}", existente.getId())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(telefoneInvalido)))
                .andExpect(status().isBadRequest());

        AtualizarFarmaceuticoRequest crfInvalido = new AtualizarFarmaceuticoRequest(
                "Dra. Bia Silva", "bia@hvu.edu.br", "(87) 98888-7777", "SEM-FORMATO");
        mockMvc.perform(patch("/api/v1/sfar/farmaceuticos/{id}", existente.getId())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(crfInvalido)))
                .andExpect(status().isBadRequest());
    }
}
