package br.edu.ufape.hvu.sfar.fornecedor;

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
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;
import org.testcontainers.containers.PostgreSQLContainer;
import org.testcontainers.junit.jupiter.Container;
import org.testcontainers.junit.jupiter.Testcontainers;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import br.edu.ufape.hvu.sfar.fornecedor.domain.FornecedorRepository;
import br.edu.ufape.hvu.sfar.fornecedor.dto.AlterarStatusFornecedorRequest;
import br.edu.ufape.hvu.sfar.fornecedor.dto.AtualizarFornecedorRequest;
import br.edu.ufape.hvu.sfar.fornecedor.dto.CriarFornecedorRequest;

@ActiveProfiles("test")
@Testcontainers
@SpringBootTest
@AutoConfigureMockMvc
class FornecedorIntegrationTest {

    private static final String CNPJ_1 = "11.222.333/0001-81";
    private static final String CNPJ_1_DIGITOS = "11222333000181";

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
    private FornecedorRepository fornecedorRepository;

    @BeforeEach
    void limparBanco() {
        fornecedorRepository.deleteAll();
    }

    @Test
    @WithMockUser(roles = "FARMACEUTICO")
    void farmaceuticoDeveRealizarCrudCompletoDeFornecedor() throws Exception {
        CriarFornecedorRequest createReq = new CriarFornecedorRequest(
                "FarmaVet Nordeste Ltda",
                "FarmaVet",
                CNPJ_1,
                "(87) 99999-1111",
                "contato@farmavet.com.br",
                true
        );

        MvcResult createResult = mockMvc.perform(post("/api/v1/sfar/fornecedores")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(createReq)))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.id").isNumber())
                .andExpect(jsonPath("$.nome").value("FarmaVet Nordeste Ltda"))
                .andExpect(jsonPath("$.nomeFantasia").value("FarmaVet"))
                .andExpect(jsonPath("$.cnpj").value(CNPJ_1_DIGITOS))
                .andExpect(jsonPath("$.ativo").value(true))
                .andReturn();

        JsonNode json = objectMapper.readTree(createResult.getResponse().getContentAsString());
        long id = json.get("id").asLong();

        mockMvc.perform(get("/api/v1/sfar/fornecedores").param("termo", "11.222.333"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(1));

        mockMvc.perform(get("/api/v1/sfar/fornecedores/opcoes"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(1));

        AtualizarFornecedorRequest updateReq = new AtualizarFornecedorRequest(
                "FarmaVet Brasil Ltda",
                "FarmaVet BR",
                CNPJ_1,
                "(87) 3761-1000",
                "vendas@farmavet.com.br",
                true
        );

        mockMvc.perform(patch("/api/v1/sfar/fornecedores/{id}", id)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(updateReq)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.nomeFantasia").value("FarmaVet BR"));

        mockMvc.perform(patch("/api/v1/sfar/fornecedores/{id}/ativo", id)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(new AlterarStatusFornecedorRequest(false))))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.ativo").value(false));

        mockMvc.perform(delete("/api/v1/sfar/fornecedores/{id}", id))
                .andExpect(status().isNoContent());
    }

    @Test
    @WithMockUser(roles = "SECRETARIO")
    void secretarioDeveReceber403EmFornecedores() throws Exception {
        mockMvc.perform(get("/api/v1/sfar/fornecedores"))
                .andExpect(status().isForbidden());
    }

    @Test
    @WithMockUser(roles = "MEDICO")
    void medicoDeveReceber403EmFornecedores() throws Exception {
        mockMvc.perform(get("/api/v1/sfar/fornecedores"))
                .andExpect(status().isForbidden());
    }

    @Test
    @WithMockUser(roles = "PATOLOGISTA")
    void patologistaDeveReceber403EmFornecedores() throws Exception {
        mockMvc.perform(get("/api/v1/sfar/fornecedores"))
                .andExpect(status().isForbidden());
    }

    @Test
    @WithMockUser(roles = "TUTOR")
    void tutorDeveReceber403EmFornecedores() throws Exception {
        mockMvc.perform(get("/api/v1/sfar/fornecedores"))
                .andExpect(status().isForbidden());
    }

    @Test
    @WithMockUser(roles = "ADMIN_LAPA")
    void adminLapaDeveReceber403EmFornecedores() throws Exception {
        mockMvc.perform(get("/api/v1/sfar/fornecedores"))
                .andExpect(status().isForbidden());
    }

    @Test
    @WithMockUser(roles = "FARMACEUTICO")
    void deveValidarCnpjInvalidoCampoDesconhecidoEIdInexistenteEmFornecedores() throws Exception {
        String payloadCampoExtra = """
                {
                  "nome": "Fornecedor Extra",
                  "cnpj": "11.222.333/0001-81",
                  "id": 99
                }
                """;
        mockMvc.perform(post("/api/v1/sfar/fornecedores")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(payloadCampoExtra))
                .andExpect(status().isBadRequest());

        CriarFornecedorRequest cnpjInvalido = new CriarFornecedorRequest(
                "Invalido Ltda", null, "11.111.111/1111-11", null, null, true
        );
        mockMvc.perform(post("/api/v1/sfar/fornecedores")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(cnpjInvalido)))
                .andExpect(status().isBadRequest());

        mockMvc.perform(get("/api/v1/sfar/fornecedores/{id}", 999999L))
                .andExpect(status().isNotFound());
    }
}
