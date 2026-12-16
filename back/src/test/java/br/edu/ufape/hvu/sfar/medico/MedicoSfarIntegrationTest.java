package br.edu.ufape.hvu.sfar.medico;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.user;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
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
import br.edu.ufape.hvu.repository.MedicoRepository;
import br.edu.ufape.hvu.sfar.medico.domain.PerfilSolicitanteSfarRepository;
import br.edu.ufape.hvu.sfar.medico.dto.AlterarEscopoAcessoMedicoRequest;
import br.edu.ufape.hvu.sfar.medico.dto.CriarMedicoSfarRequest;
import br.edu.ufape.hvu.sfar.shared.dto.RedefinirSenhaRequest;
import br.edu.ufape.hvu.sfar.shared.integration.KeycloakFarmaciaPort;

@ActiveProfiles("test")
@Testcontainers
@SpringBootTest
@AutoConfigureMockMvc
class MedicoSfarIntegrationTest {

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
    private MedicoRepository medicoRepository;

    @Autowired
    private PerfilSolicitanteSfarRepository perfilSolicitanteSfarRepository;

    @MockitoBean
    private KeycloakFarmaciaPort keycloakFarmaciaPort;

    @BeforeEach
    void limpar() {
        perfilSolicitanteSfarRepository.deleteAll();
        medicoRepository.deleteAll();
    }

    @Test
    @WithMockUser(roles = "FARMACEUTICO")
    void deveCadastrarListarFiltrarERedefinirSenhaDeMedicoSemPermitirExclusao() throws Exception {
        when(keycloakFarmaciaPort.criarUsuarioMedico(anyString(), anyString(), anyString()))
                .thenReturn("kc-sub-med-novo");

        CriarMedicoSfarRequest request = new CriarMedicoSfarRequest(
                "Dra. Beatriz Costa",
                "beatriz.med@hvu.edu.br",
                "333.444.555-66",
                "(87) 98888-7777",
                "crmv-pe 8765",
                "SenhaMedico123"
        );

        MvcResult created = mockMvc.perform(post("/api/v1/sfar/medicos")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.nome").value("Dra. Beatriz Costa"))
                .andExpect(jsonPath("$.crmv").value("CRMV-PE 8765"))
                .andReturn();

        JsonNode body = objectMapper.readTree(created.getResponse().getContentAsString());
        long medicoId = body.get("id").asLong();
        assertThat(medicoRepository.findById(medicoId)).isPresent();
        verify(keycloakFarmaciaPort).criarUsuarioMedico("333.444.555-66", "beatriz.med@hvu.edu.br", "SenhaMedico123");

        // Listagem e filtro por termo
        mockMvc.perform(get("/api/v1/sfar/medicos").param("termo", "8765"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(1))
                .andExpect(jsonPath("$[0].nome").value("Dra. Beatriz Costa"));

        // Duplicidade de CPF -> 409
        CriarMedicoSfarRequest dupCpf = new CriarMedicoSfarRequest(
                "Outro Medico", "outro@hvu.edu.br", "33344455566", null, "CRMV-PE 9999", "SenhaMedico123"
        );
        mockMvc.perform(post("/api/v1/sfar/medicos")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(dupCpf)))
                .andExpect(status().isConflict());

        // Redefinição direta de senha -> 204
        mockMvc.perform(post("/api/v1/sfar/medicos/{id}/redefinir-senha", medicoId)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(new RedefinirSenhaRequest("NovaSenhaMed456"))))
                .andExpect(status().isNoContent());
        verify(keycloakFarmaciaPort).redefinirSenhaUsuario("kc-sub-med-novo", "NovaSenhaMed456");

        // DELETE não existe / não permitido (404)
        mockMvc.perform(delete("/api/v1/sfar/medicos/{id}", medicoId))
                .andExpect(status().isNotFound());
    }

    @Test
    void deveCriarAlternarEConsultarEscopoSomenteFarmaciaComControleDeAcesso() throws Exception {
        when(keycloakFarmaciaPort.criarUsuarioMedico(anyString(), anyString(), anyString()))
                .thenReturn("kc-sub-med-sfar-only");

        CriarMedicoSfarRequest request = new CriarMedicoSfarRequest(
                "Prof. Renato Patologia",
                "renato.patologia@hvu.edu.br",
                "444.555.666-77",
                "(87) 98777-6666",
                "CRMV-PE 11223",
                "SenhaSfar123",
                true
        );

        MvcResult created = mockMvc.perform(post("/api/v1/sfar/medicos")
                        .with(user("farmaceutico-sub").roles("FARMACEUTICO"))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.somenteFarmacia").value(true))
                .andReturn();

        long medicoId = objectMapper.readTree(created.getResponse().getContentAsString()).get("id").asLong();

        // Listagem retorna somenteFarmacia = true
        mockMvc.perform(get("/api/v1/sfar/medicos")
                        .with(user("farmaceutico-sub").roles("FARMACEUTICO")))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].somenteFarmacia").value(true));

        // Proprio medico consulta seu escopo -> true
        mockMvc.perform(get("/api/v1/sfar/conta/escopo")
                        .with(user("kc-sub-med-sfar-only").roles("MEDICO")))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.somenteFarmacia").value(true));

        // Farmaceutico alterna para HVU Completo + Farmacia -> false
        mockMvc.perform(patch("/api/v1/sfar/medicos/{id}/escopo-acesso", medicoId)
                        .with(user("farmaceutico-sub").roles("FARMACEUTICO"))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(new AlterarEscopoAcessoMedicoRequest(false))))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.somenteFarmacia").value(false));

        // Consulta do medico reflete imediatamente -> false
        mockMvc.perform(get("/api/v1/sfar/conta/escopo")
                        .with(user("kc-sub-med-sfar-only").roles("MEDICO")))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.somenteFarmacia").value(false));

        // Medico e Secretario nao podem alterar escopo (403)
        mockMvc.perform(patch("/api/v1/sfar/medicos/{id}/escopo-acesso", medicoId)
                        .with(user("kc-sub-med-sfar-only").roles("MEDICO"))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(new AlterarEscopoAcessoMedicoRequest(true))))
                .andExpect(status().isForbidden());

        mockMvc.perform(patch("/api/v1/sfar/medicos/{id}/escopo-acesso", medicoId)
                        .with(user("sec-sub").roles("SECRETARIO"))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(new AlterarEscopoAcessoMedicoRequest(true))))
                .andExpect(status().isForbidden());

        // Secretario nao pode consultar escopo da conta SFAR (403)
        mockMvc.perform(get("/api/v1/sfar/conta/escopo")
                        .with(user("sec-sub").roles("SECRETARIO")))
                .andExpect(status().isForbidden());
    }

    @Test
    void deveListarMedicoLegadoJaCadastradoSemDeletedPreenchidoEPermitirAlternarEscopoDepois() throws Exception {
        br.edu.ufape.hvu.model.Medico legado = new br.edu.ufape.hvu.model.Medico();
        legado.setNome("Dr. Legado HVU");
        legado.setEmail("legado.hvu@ufape.edu.br");
        legado.setCpf("555.666.777-88");
        legado.setTelefone("(87) 98111-2222");
        legado.setCrmv("CRMV-PE 1010");
        legado.setUserId("kc-sub-legado-hvu");
        legado.setDeleted(null);
        long legadoId = medicoRepository.save(legado).getId();

        // Deve aparecer na listagem com somenteFarmacia = false (padrao HVU Completo)
        mockMvc.perform(get("/api/v1/sfar/medicos")
                        .with(user("farmaceutico-sub").roles("FARMACEUTICO")))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(1))
                .andExpect(jsonPath("$[0].id").value(legadoId))
                .andExpect(jsonPath("$[0].somenteFarmacia").value(false));

        // Farmaceutico desativa acesso a agendamentos/fichas depois do cadastro -> somenteFarmacia = true
        mockMvc.perform(patch("/api/v1/sfar/medicos/{id}/escopo-acesso", legadoId)
                        .with(user("farmaceutico-sub").roles("FARMACEUTICO"))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(new AlterarEscopoAcessoMedicoRequest(true))))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.somenteFarmacia").value(true));

        // Escopo do medico legado passa a retornar true
        mockMvc.perform(get("/api/v1/sfar/conta/escopo")
                        .with(user("kc-sub-legado-hvu").roles("MEDICO")))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.somenteFarmacia").value(true));

        // Farmaceutico reativa acesso completo ao HVU -> somenteFarmacia = false
        mockMvc.perform(patch("/api/v1/sfar/medicos/{id}/escopo-acesso", legadoId)
                        .with(user("farmaceutico-sub").roles("FARMACEUTICO"))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(new AlterarEscopoAcessoMedicoRequest(false))))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.somenteFarmacia").value(false));
    }

    @Test
    @WithMockUser(roles = "FARMACEUTICO")
    void devePermitirCadastrarEstagiariosSemCrmvOuRegistroSemConflito() throws Exception {
        when(keycloakFarmaciaPort.criarUsuarioMedico(anyString(), anyString(), anyString()))
                .thenReturn("kc-sub-estagiario-1", "kc-sub-estagiario-2");

        CriarMedicoSfarRequest estagiario1 = new CriarMedicoSfarRequest(
                "Lucas Estagiário",
                "lucas.estagiario@hvu.edu.br",
                "666.777.888-99",
                "(87) 98222-3333",
                null,
                "SenhaEstag123",
                true
        );

        mockMvc.perform(post("/api/v1/sfar/medicos")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(estagiario1)))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.nome").value("Lucas Estagiário"))
                .andExpect(jsonPath("$.crmv").doesNotExist())
                .andExpect(jsonPath("$.somenteFarmacia").value(true));

        CriarMedicoSfarRequest estagiario2 = new CriarMedicoSfarRequest(
                "Marina Estagiária",
                "marina.estagiaria@hvu.edu.br",
                "777.888.999-00",
                null,
                "   ",
                "SenhaEstag456",
                true
        );

        mockMvc.perform(post("/api/v1/sfar/medicos")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(estagiario2)))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.nome").value("Marina Estagiária"))
                .andExpect(jsonPath("$.crmv").doesNotExist())
                .andExpect(jsonPath("$.somenteFarmacia").value(true));
    }

    @Test
    @WithMockUser(roles = "MEDICO")
    void medicoNaoDeveAcessarGestaoDeMedicosSfar() throws Exception {
        mockMvc.perform(get("/api/v1/sfar/medicos")).andExpect(status().isForbidden());
    }

    @Test
    @WithMockUser(roles = "SECRETARIO")
    void secretarioNaoDeveAcessarGestaoDeMedicosSfar() throws Exception {
        mockMvc.perform(get("/api/v1/sfar/medicos")).andExpect(status().isForbidden());
    }

    @Test
    @WithMockUser(roles = "TUTOR")
    void tutorNaoDeveAcessarGestaoDeMedicosSfar() throws Exception {
        mockMvc.perform(get("/api/v1/sfar/medicos")).andExpect(status().isForbidden());
    }

    @Test
    @WithMockUser(roles = "PATOLOGISTA")
    void patologistaNaoDeveAcessarGestaoDeMedicosSfar() throws Exception {
        mockMvc.perform(get("/api/v1/sfar/medicos")).andExpect(status().isForbidden());
    }

    @Test
    @WithMockUser(roles = "ADMIN_LAPA")
    void adminLapaNaoDeveAcessarGestaoDeMedicosSfar() throws Exception {
        mockMvc.perform(get("/api/v1/sfar/medicos")).andExpect(status().isForbidden());
    }
}
