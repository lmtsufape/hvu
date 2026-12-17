package br.edu.ufape.hvu.sfar.configuracao;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.jwt;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.time.LocalDate;
import java.time.LocalTime;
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
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;
import org.testcontainers.containers.PostgreSQLContainer;
import org.testcontainers.junit.jupiter.Container;
import org.testcontainers.junit.jupiter.Testcontainers;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import br.edu.ufape.hvu.sfar.configuracao.domain.ConfiguracaoSfar;
import br.edu.ufape.hvu.sfar.configuracao.domain.ConfiguracaoSfarRepository;
import br.edu.ufape.hvu.sfar.configuracao.domain.FeriadoSfarRepository;
import br.edu.ufape.hvu.sfar.configuracao.dto.AtualizarConfiguracaoSfarRequest;
import br.edu.ufape.hvu.sfar.configuracao.dto.CriarFeriadoSfarRequest;
import br.edu.ufape.hvu.sfar.shared.domain.ExpedienteSfarPolicy;

@ActiveProfiles("test")
@Testcontainers
@SpringBootTest
@AutoConfigureMockMvc
class ConfiguracaoSfarIntegrationTest {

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
    private ConfiguracaoSfarRepository configuracaoRepository;

    @Autowired
    private FeriadoSfarRepository feriadoRepository;

    @Autowired
    private ExpedienteSfarPolicy expedientePolicy;

    @BeforeEach
    void preparar() {
        feriadoRepository.deleteAll();
        ConfiguracaoSfar cfg = configuracaoRepository.findById(ConfiguracaoSfar.ID_UNICO)
                .orElseGet(ConfiguracaoSfar::criarPadrao);
        cfg.aplicarPadroes(null);
        configuracaoRepository.save(cfg);
    }

    @Test
    void deveConsultarAtualizarERestaurarConfiguracoesRefletindoNoExpediente() throws Exception {
        var jwtFarma = jwt().jwt(j -> j.subject("sub-cfg-farma"))
                .authorities(new SimpleGrantedAuthority("ROLE_FARMACEUTICO"));

        mockMvc.perform(get("/api/v1/sfar/configuracoes").with(jwtFarma))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.diasUteisRetirada").value(4))
                .andExpect(jsonPath("$.diasAlertaVencimento").value(60));

        AtualizarConfiguracaoSfarRequest req = new AtualizarConfiguracaoSfarRequest(
                LocalTime.of(8, 0),
                LocalTime.of(12, 0),
                LocalTime.of(13, 30),
                LocalTime.of(17, 0),
                LocalTime.of(9, 0),
                LocalTime.of(15, 30),
                5,
                3,
                72,
                18,
                4,
                45,
                120
        );

        mockMvc.perform(put("/api/v1/sfar/configuracoes")
                        .with(jwtFarma)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(req)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.diasUteisRetirada").value(5))
                .andExpect(jsonPath("$.diasAlertaVencimento").value(45));

        assertThat(expedientePolicy.obterParametros().diasUteisRetirada()).isEqualTo(5);
        assertThat(expedientePolicy.obterParametros().diasAlertaVencimento()).isEqualTo(45);

        // Médico pode consultar resumo de expediente atualizado (incluindo status ao vivo)
        mockMvc.perform(get("/api/v1/sfar/configuracoes/expediente")
                        .with(jwt().jwt(j -> j.subject("sub-med")).authorities(new SimpleGrantedAuthority("ROLE_MEDICO"))))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.diasUteisRetirada").value(5))
                .andExpect(jsonPath("$.horasUteisContingencia").value(72))
                .andExpect(jsonPath("$.emExpedienteAgora").isBoolean())
                .andExpect(jsonPath("$.diaUtilHoje").isBoolean())
                .andExpect(jsonPath("$.feriadoOuRecessoHoje").isBoolean());

        // Restaurar padrões
        mockMvc.perform(post("/api/v1/sfar/configuracoes/restaurar-padroes").with(jwtFarma))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.diasUteisRetirada").value(4))
                .andExpect(jsonPath("$.diasAlertaVencimento").value(60));
    }

    @Test
    @WithMockUser(roles = "FARMACEUTICO")
    void deveGerenciarFeriadosLocaisEExecutarRotinasSobDemanda() throws Exception {
        LocalDate dataFeriado = LocalDate.of(2026, 6, 24);
        assertThat(expedientePolicy.isFeriado(dataFeriado)).isFalse();

        CriarFeriadoSfarRequest req = new CriarFeriadoSfarRequest(dataFeriado, "São João", true);
        MvcResult created = mockMvc.perform(post("/api/v1/sfar/configuracoes/feriados")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(req)))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.descricao").value("São João"))
                .andExpect(jsonPath("$.recorrenteAnual").value(true))
                .andReturn();

        JsonNode body = objectMapper.readTree(created.getResponse().getContentAsString());
        long feriadoId = body.get("id").asLong();

        // Passa a valer imediatamente em ExpedienteSfarPolicy (inclusive para anos seguintes por ser recorrente)
        assertThat(expedientePolicy.isFeriado(LocalDate.of(2026, 6, 24))).isTrue();
        assertThat(expedientePolicy.isFeriado(LocalDate.of(2027, 6, 24))).isTrue();

        // Duplicidade -> 409
        mockMvc.perform(post("/api/v1/sfar/configuracoes/feriados")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(req)))
                .andExpect(status().isConflict());

        // Listagem traz feriados nacionais + local
        mockMvc.perform(get("/api/v1/sfar/configuracoes/feriados").param("ano", "2026"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(14));

        // Edição de feriado para período de recesso (ex.: 24/06 a 26/06) via PUT
        CriarFeriadoSfarRequest editReq = new CriarFeriadoSfarRequest(
                LocalDate.of(2026, 6, 24),
                LocalDate.of(2026, 6, 26),
                "Recesso Junino UFAPE",
                true);
        mockMvc.perform(put("/api/v1/sfar/configuracoes/feriados/{id}", feriadoId)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(editReq)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.dataFim").value("2026-06-26"))
                .andExpect(jsonPath("$.descricao").value("Recesso Junino UFAPE"));
        assertThat(expedientePolicy.isFeriado(LocalDate.of(2026, 6, 25))).isTrue();
        assertThat(expedientePolicy.isFeriado(LocalDate.of(2026, 6, 26))).isTrue();
        assertThat(expedientePolicy.isFeriado(LocalDate.of(2027, 6, 25))).isTrue();

        // Remoção restaura dias úteis do período
        mockMvc.perform(delete("/api/v1/sfar/configuracoes/feriados/{id}", feriadoId))
                .andExpect(status().isNoContent());
        assertThat(expedientePolicy.isFeriado(LocalDate.of(2026, 6, 24))).isFalse();
        assertThat(expedientePolicy.isFeriado(LocalDate.of(2026, 6, 25))).isFalse();

        // Execução manual de rotinas sob demanda
        mockMvc.perform(post("/api/v1/sfar/configuracoes/executar-rotinas"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.executadoEm").isNotEmpty())
                .andExpect(jsonPath("$.lotesMarcadosVencidos").isNumber());
    }

    @Test
    @WithMockUser(roles = "MEDICO")
    void medicoNaoDeveAlterarConfiguracoesNemExecutarRotinas() throws Exception {
        mockMvc.perform(get("/api/v1/sfar/configuracoes")).andExpect(status().isForbidden());
        mockMvc.perform(post("/api/v1/sfar/configuracoes/executar-rotinas")).andExpect(status().isForbidden());
        mockMvc.perform(get("/api/v1/sfar/configuracoes/feriados")).andExpect(status().isForbidden());
    }

    @Test
    @WithMockUser(roles = "SECRETARIO")
    void secretarioNaoDeveAcessarConfiguracoesNemExpedienteSfar() throws Exception {
        mockMvc.perform(get("/api/v1/sfar/configuracoes")).andExpect(status().isForbidden());
        mockMvc.perform(get("/api/v1/sfar/configuracoes/expediente")).andExpect(status().isForbidden());
        mockMvc.perform(post("/api/v1/sfar/configuracoes/executar-rotinas")).andExpect(status().isForbidden());
    }

    @Test
    @WithMockUser(roles = "TUTOR")
    void tutorNaoDeveAcessarConfiguracoesSfar() throws Exception {
        mockMvc.perform(get("/api/v1/sfar/configuracoes")).andExpect(status().isForbidden());
    }
}
