package br.edu.ufape.hvu;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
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
import org.springframework.dao.DataIntegrityViolationException;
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
import br.edu.ufape.hvu.controller.dto.request.FornecedorRequest;
import br.edu.ufape.hvu.controller.dto.request.FornecedorStatusRequest;
import br.edu.ufape.hvu.model.Fornecedor;
import br.edu.ufape.hvu.repository.FornecedorRepository;

@ActiveProfiles("test")
@Testcontainers
@SpringBootTest
@AutoConfigureMockMvc
class FornecedorIntegrationTest {

    private static final String CNPJ_1 = "11.222.333/0001-81";
    private static final String CNPJ_1_DIGITOS = "11222333000181";
    private static final String CNPJ_2 = "04.252.011/0001-10";
    private static final String CNPJ_2_DIGITOS = "04252011000110";
    private static final String CNPJ_3 = "27.865.757/0001-02";
    private static final String CNPJ_3_DIGITOS = "27865757000102";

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
    @WithMockUser(roles = "SECRETARIO")
    void secretarioDeveRealizarCrudCompletoDeFornecedorComToggleDeStatus() throws Exception {
        FornecedorRequest createRequest = criarRequestValido("FarmaVet Ltda", CNPJ_1);

        MvcResult createResult = mockMvc.perform(post("/api/v1/fornecedor")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(createRequest)))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.id").isNumber())
                .andExpect(jsonPath("$.nome").value("FarmaVet Ltda"))
                .andExpect(jsonPath("$.cnpj").value(CNPJ_1_DIGITOS))
                .andExpect(jsonPath("$.contato").value("(87) 99999-1111"))
                .andExpect(jsonPath("$.email").value("contato@farmavet.com.br"))
                .andExpect(jsonPath("$.ativo").value(true))
                .andReturn();

        JsonNode createdJson = objectMapper.readTree(createResult.getResponse().getContentAsString());
        long id = createdJson.get("id").asLong();

        mockMvc.perform(get("/api/v1/fornecedor"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(1))
                .andExpect(jsonPath("$[0].cnpj").value(CNPJ_1_DIGITOS));

        mockMvc.perform(get("/api/v1/fornecedor/{id}", id))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id").value(id))
                .andExpect(jsonPath("$.nome").value("FarmaVet Ltda"));

        // Edita e inativa pelo formulário
        FornecedorRequest updateRequest = criarRequestValido("FarmaVet Nordeste", CNPJ_1);
        updateRequest.setContato("(87) 3764-2222");
        updateRequest.setAtivo(false);

        mockMvc.perform(patch("/api/v1/fornecedor/{id}", id)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(updateRequest)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id").value(id))
                .andExpect(jsonPath("$.nome").value("FarmaVet Nordeste"))
                .andExpect(jsonPath("$.contato").value("(87) 3764-2222"))
                .andExpect(jsonPath("$.ativo").value(false));

        // Reativa pelo toggle dedicado da listagem
        FornecedorStatusRequest reativar = new FornecedorStatusRequest();
        reativar.setAtivo(true);

        mockMvc.perform(patch("/api/v1/fornecedor/{id}/ativo", id)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(reativar)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id").value(id))
                .andExpect(jsonPath("$.ativo").value(true));

        mockMvc.perform(delete("/api/v1/fornecedor/{id}", id))
                .andExpect(status().isNoContent());

        mockMvc.perform(get("/api/v1/fornecedor/{id}", id))
                .andExpect(status().isNotFound());
    }

    @Test
    @WithMockUser(roles = "SECRETARIO")
    void devePermitirCamposOpcionaisNulosECadastroJaInativo() throws Exception {
        FornecedorRequest request = new FornecedorRequest();
        request.setNome("Fornecedor Simples");
        request.setCnpj(CNPJ_2);
        request.setContato(null);
        request.setEmail(null);
        request.setAtivo(false);

        mockMvc.perform(post("/api/v1/fornecedor")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.nome").value("Fornecedor Simples"))
                .andExpect(jsonPath("$.cnpj").value(CNPJ_2_DIGITOS))
                .andExpect(jsonPath("$.contato").doesNotExist())
                .andExpect(jsonPath("$.email").doesNotExist())
                .andExpect(jsonPath("$.ativo").value(false));
    }

    @Test
    @WithMockUser(roles = "SECRETARIO")
    void devePesquisarFornecedoresPorNomeCnpjComMascaraEmailEStatus() throws Exception {
        salvarFornecedor("AgroVet Brasil", CNPJ_1_DIGITOS, "(87) 99999-1000", "vendas@agrovet.com", true);
        salvarFornecedor("BioLab Insumos", CNPJ_2_DIGITOS, "(81) 98888-2000", "sac@biolab.com", true);
        salvarFornecedor("AgroVet Sul", CNPJ_3_DIGITOS, "(51) 97777-3000", "sul@agrovet.com", false);

        // Pesquisa por nome (case-insensitive)
        mockMvc.perform(get("/api/v1/fornecedor").param("termo", "agrovet"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(2));

        // Pesquisa combinando termo + ativo=true
        mockMvc.perform(get("/api/v1/fornecedor").param("termo", "agrovet").param("ativo", "true"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(1))
                .andExpect(jsonPath("$[0].cnpj").value(CNPJ_1_DIGITOS));

        // Pesquisa por CNPJ com pontuação
        mockMvc.perform(get("/api/v1/fornecedor").param("termo", "04.252.011"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(1))
                .andExpect(jsonPath("$[0].nome").value("BioLab Insumos"));

        // Pesquisa por e-mail
        mockMvc.perform(get("/api/v1/fornecedor").param("termo", "sac@biolab"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(1))
                .andExpect(jsonPath("$[0].cnpj").value(CNPJ_2_DIGITOS));

        // Filtro apenas por inativos
        mockMvc.perform(get("/api/v1/fornecedor").param("ativo", "false"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(1))
                .andExpect(jsonPath("$[0].cnpj").value(CNPJ_3_DIGITOS));
    }

    @Test
    @WithMockUser(roles = "SECRETARIO")
    void deveRejeitarCnpjDuplicadoComOuSemMascaraAoCriarEAtualizar() throws Exception {
        Fornecedor primeiro = salvarFornecedor("Fornecedor 1", CNPJ_1_DIGITOS, null, null, true);
        Fornecedor segundo = salvarFornecedor("Fornecedor 2", CNPJ_2_DIGITOS, null, null, true);

        FornecedorRequest duplicadoCreate = criarRequestValido("Outro Nome", CNPJ_1);
        mockMvc.perform(post("/api/v1/fornecedor")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(duplicadoCreate)))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.message").value("Já existe um fornecedor cadastrado com o CNPJ informado."));

        FornecedorRequest duplicadoUpdate = criarRequestValido("Fornecedor 2 Editado", primeiro.getCnpj());
        mockMvc.perform(patch("/api/v1/fornecedor/{id}", segundo.getId())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(duplicadoUpdate)))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.message").value("Já existe um fornecedor cadastrado com o CNPJ informado."));
    }

    @Test
    @WithMockUser(roles = "SECRETARIO")
    void deveRejeitarDadosInvalidosDeEntrada() throws Exception {
        FornecedorRequest semNome = criarRequestValido("   ", CNPJ_1);
        mockMvc.perform(post("/api/v1/fornecedor")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(semNome)))
                .andExpect(status().isBadRequest());

        FornecedorRequest semCnpj = criarRequestValido("Empresa", "");
        mockMvc.perform(post("/api/v1/fornecedor")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(semCnpj)))
                .andExpect(status().isBadRequest());

        FornecedorRequest cnpjInvalido = criarRequestValido("Empresa", "11.222.333/0001-99");
        mockMvc.perform(post("/api/v1/fornecedor")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(cnpjInvalido)))
                .andExpect(status().isBadRequest());

        FornecedorRequest cnpjRepetido = criarRequestValido("Empresa", "11.111.111/1111-11");
        mockMvc.perform(post("/api/v1/fornecedor")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(cnpjRepetido)))
                .andExpect(status().isBadRequest());

        FornecedorRequest emailInvalido = criarRequestValido("Empresa", CNPJ_1);
        emailInvalido.setEmail("email-invalido");
        mockMvc.perform(post("/api/v1/fornecedor")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(emailInvalido)))
                .andExpect(status().isBadRequest());
    }

    @Test
    @WithMockUser(roles = "SECRETARIO")
    void deveValidarAlteracaoDeStatusComPayloadInvalidoOuIdInexistente() throws Exception {
        Fornecedor existente = salvarFornecedor("Fornecedor Status", CNPJ_1_DIGITOS, null, null, true);

        mockMvc.perform(patch("/api/v1/fornecedor/{id}/ativo", existente.getId())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{}"))
                .andExpect(status().isBadRequest());

        FornecedorStatusRequest statusRequest = new FornecedorStatusRequest();
        statusRequest.setAtivo(false);

        mockMvc.perform(patch("/api/v1/fornecedor/{id}/ativo", 999999L)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(statusRequest)))
                .andExpect(status().isNotFound());
    }

    @Test
    void deveRejeitarRequisicaoSemAutenticacao() throws Exception {
        mockMvc.perform(get("/api/v1/fornecedor"))
                .andExpect(status().isUnauthorized());
    }

    @Test
    @WithMockUser(roles = "MEDICO")
    void medicoPodeConsultarEPesquisarMasNaoPodeAlterarFornecedor() throws Exception {
        Fornecedor existente = salvarFornecedor("Fornecedor Med", CNPJ_1_DIGITOS, null, null, true);
        FornecedorRequest request = criarRequestValido("Outro", CNPJ_2);
        FornecedorStatusRequest statusRequest = new FornecedorStatusRequest();
        statusRequest.setAtivo(false);

        mockMvc.perform(get("/api/v1/fornecedor").param("termo", "Med"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(1));

        mockMvc.perform(get("/api/v1/fornecedor/{id}", existente.getId()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.cnpj").value(CNPJ_1_DIGITOS));

        mockMvc.perform(post("/api/v1/fornecedor")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isForbidden());

        mockMvc.perform(patch("/api/v1/fornecedor/{id}", existente.getId())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isForbidden());

        mockMvc.perform(patch("/api/v1/fornecedor/{id}/ativo", existente.getId())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(statusRequest)))
                .andExpect(status().isForbidden());

        mockMvc.perform(delete("/api/v1/fornecedor/{id}", existente.getId()))
                .andExpect(status().isForbidden());
    }

    @Test
    @WithMockUser(roles = "TUTOR")
    void tutorNaoDeveTerAcessoAFornecedor() throws Exception {
        Fornecedor existente = salvarFornecedor("Fornecedor Tutor", CNPJ_1_DIGITOS, null, null, true);
        FornecedorRequest request = criarRequestValido("Outro", CNPJ_2);
        FornecedorStatusRequest statusRequest = new FornecedorStatusRequest();
        statusRequest.setAtivo(false);

        mockMvc.perform(get("/api/v1/fornecedor"))
                .andExpect(status().isForbidden());

        mockMvc.perform(get("/api/v1/fornecedor/{id}", existente.getId()))
                .andExpect(status().isForbidden());

        mockMvc.perform(post("/api/v1/fornecedor")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isForbidden());

        mockMvc.perform(patch("/api/v1/fornecedor/{id}", existente.getId())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isForbidden());

        mockMvc.perform(patch("/api/v1/fornecedor/{id}/ativo", existente.getId())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(statusRequest)))
                .andExpect(status().isForbidden());

        mockMvc.perform(delete("/api/v1/fornecedor/{id}", existente.getId()))
                .andExpect(status().isForbidden());
    }

    @Test
    void bancoDeveAplicarConstraintDeUnicidadeDeCnpj() {
        salvarFornecedor("Fornecedor Banco", CNPJ_1_DIGITOS, null, null, true);

        Fornecedor duplicado = new Fornecedor(0L, "Outro", CNPJ_1_DIGITOS, null, null, true);
        assertThatThrownBy(() -> fornecedorRepository.saveAndFlush(duplicado))
                .isInstanceOf(DataIntegrityViolationException.class);

        assertThat(fornecedorRepository.findByCnpj(CNPJ_1_DIGITOS)).isPresent();
    }

    private FornecedorRequest criarRequestValido(String nome, String cnpj) {
        FornecedorRequest request = new FornecedorRequest();
        request.setNome(nome);
        request.setCnpj(cnpj);
        request.setContato("(87) 99999-1111");
        request.setEmail("contato@farmavet.com.br");
        return request;
    }

    private Fornecedor salvarFornecedor(
            String nome,
            String cnpj,
            String contato,
            String email,
            boolean ativo) {
        Fornecedor fornecedor = new Fornecedor();
        fornecedor.setNome(nome);
        fornecedor.setCnpj(cnpj);
        fornecedor.setContato(contato);
        fornecedor.setEmail(email);
        fornecedor.setAtivo(ativo);
        return fornecedorRepository.saveAndFlush(fornecedor);
    }
}
