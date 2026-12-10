package br.edu.ufape.hvu.sfar.produto;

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
import br.edu.ufape.hvu.sfar.produto.domain.ProdutoRepository;
import br.edu.ufape.hvu.sfar.produto.dto.AlterarStatusProdutoRequest;
import br.edu.ufape.hvu.sfar.produto.dto.AtualizarProdutoRequest;
import br.edu.ufape.hvu.sfar.produto.dto.CriarProdutoRequest;

@ActiveProfiles("test")
@Testcontainers
@SpringBootTest
@AutoConfigureMockMvc
class ProdutoIntegrationTest {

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
    private ProdutoRepository produtoRepository;

    @BeforeEach
    void limparBanco() {
        produtoRepository.deleteAll();
    }

    @Test
    @WithMockUser(roles = "FARMACEUTICO")
    void farmaceuticoDeveRealizarCrudCompletoDeProdutoComControleEspecialELimites() throws Exception {
        CriarProdutoRequest createReq = new CriarProdutoRequest(
                "MED-100",
                "Cloridrato de Tramadol 50mg",
                "Analgésico opioide",
                "Medicamento",
                "AMP",
                9.80,
                "ANVISA-344-100",
                true,
                true,
                15,
                120,
                true
        );

        MvcResult createResult = mockMvc.perform(post("/api/v1/sfar/produtos")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(createReq)))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.id").isNumber())
                .andExpect(jsonPath("$.codigo").value("MED-100"))
                .andExpect(jsonPath("$.controleEspecial").value(true))
                .andExpect(jsonPath("$.exigeReceituario").value(true))
                .andExpect(jsonPath("$.estoqueMinimo").value(15))
                .andExpect(jsonPath("$.estoqueMaximo").value(120))
                .andExpect(jsonPath("$.ativo").value(true))
                .andReturn();

        JsonNode createdJson = objectMapper.readTree(createResult.getResponse().getContentAsString());
        long id = createdJson.get("id").asLong();

        mockMvc.perform(get("/api/v1/sfar/produtos")
                        .param("termo", "tramadol")
                        .param("controleEspecial", "true"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(1));

        mockMvc.perform(get("/api/v1/sfar/produtos/opcoes")
                        .param("controleEspecial", "true"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(1))
                .andExpect(jsonPath("$[0].codigo").value("MED-100"));

        AtualizarProdutoRequest updateReq = new AtualizarProdutoRequest(
                "MED-100",
                "Tramadol 50mg/mL",
                "Atualizado",
                "Medicamento",
                "AMP",
                10.50,
                "ANVISA-344-100",
                true,
                true,
                20,
                200,
                true
        );

        mockMvc.perform(patch("/api/v1/sfar/produtos/{id}", id)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(updateReq)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.estoqueMinimo").value(20))
                .andExpect(jsonPath("$.estoqueMaximo").value(200));

        mockMvc.perform(patch("/api/v1/sfar/produtos/{id}/ativo", id)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(new AlterarStatusProdutoRequest(false))))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.ativo").value(false));

        mockMvc.perform(delete("/api/v1/sfar/produtos/{id}", id))
                .andExpect(status().isNoContent());
    }

    @Test
    @WithMockUser(roles = "MEDICO")
    void medicoDeveConsultarApenasOpcoesEReceber403EmCatalogoEEscrita() throws Exception {
        mockMvc.perform(get("/api/v1/sfar/produtos/opcoes"))
                .andExpect(status().isOk());

        mockMvc.perform(get("/api/v1/sfar/produtos"))
                .andExpect(status().isForbidden());

        mockMvc.perform(get("/api/v1/sfar/produtos/1"))
                .andExpect(status().isForbidden());

        CriarProdutoRequest req = new CriarProdutoRequest(
                "MED-200", "Dipirona", null, "Medicamento", "FR", 10.0, null, false, false, 0, null, true
        );
        mockMvc.perform(post("/api/v1/sfar/produtos")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(req)))
                .andExpect(status().isForbidden());
    }

    @Test
    @WithMockUser(roles = "SECRETARIO")
    void secretarioDeveReceber403EmLeituraEEscritaDeProdutos() throws Exception {
        mockMvc.perform(get("/api/v1/sfar/produtos"))
                .andExpect(status().isForbidden());

        mockMvc.perform(get("/api/v1/sfar/produtos/opcoes"))
                .andExpect(status().isForbidden());

        CriarProdutoRequest req = new CriarProdutoRequest(
                "MED-300", "Dipirona", null, "Medicamento", "FR", 10.0, null, false, false, 0, null, true
        );
        mockMvc.perform(post("/api/v1/sfar/produtos")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(req)))
                .andExpect(status().isForbidden());
    }

    @Test
    @WithMockUser(roles = "TUTOR")
    void tutorDeveReceber403EmProdutos() throws Exception {
        mockMvc.perform(get("/api/v1/sfar/produtos"))
                .andExpect(status().isForbidden());
        mockMvc.perform(get("/api/v1/sfar/produtos/opcoes"))
                .andExpect(status().isForbidden());
    }

    @Test
    @WithMockUser(roles = "PATOLOGISTA")
    void patologistaDeveReceber403EmProdutos() throws Exception {
        mockMvc.perform(get("/api/v1/sfar/produtos"))
                .andExpect(status().isForbidden());
        mockMvc.perform(get("/api/v1/sfar/produtos/opcoes"))
                .andExpect(status().isForbidden());
    }

    @Test
    @WithMockUser(roles = "ADMIN_LAPA")
    void adminLapaDeveReceber403EmProdutos() throws Exception {
        mockMvc.perform(get("/api/v1/sfar/produtos"))
                .andExpect(status().isForbidden());
    }

    @Test
    @WithMockUser(roles = "FARMACEUTICO")
    void deveValidarRegrasDeEntradaCampoDesconhecidoEIdInexistenteEmProdutos() throws Exception {
        String payloadCampoExtra = """
                {
                  "codigo": "MED-999",
                  "nome": "Produto Extra",
                  "categoria": "Medicamento",
                  "unidadeMedida": "UN",
                  "valorUnitario": 5.0,
                  "id": 99
                }
                """;
        mockMvc.perform(post("/api/v1/sfar/produtos")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(payloadCampoExtra))
                .andExpect(status().isBadRequest());

        CriarProdutoRequest limitesInvalidos = new CriarProdutoRequest(
                "MED-998", "Limites Inválidos", null, "Medicamento", "UN", 5.0, null, false, false, 50, 10, true
        );
        mockMvc.perform(post("/api/v1/sfar/produtos")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(limitesInvalidos)))
                .andExpect(status().isBadRequest());

        mockMvc.perform(get("/api/v1/sfar/produtos/{id}", 999999L))
                .andExpect(status().isNotFound());
    }
}
