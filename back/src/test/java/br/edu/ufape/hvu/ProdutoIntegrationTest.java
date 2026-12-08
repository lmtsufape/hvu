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
import br.edu.ufape.hvu.controller.dto.request.ProdutoRequest;
import br.edu.ufape.hvu.controller.dto.request.ProdutoStatusRequest;
import br.edu.ufape.hvu.model.Produto;
import br.edu.ufape.hvu.repository.ProdutoRepository;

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
    @WithMockUser(roles = "SECRETARIO")
    void secretarioDeveRealizarCrudCompletoDeProdutoComToggleDeStatus() throws Exception {
        ProdutoRequest createRequest = criarRequestValido("SFAR-001", "Dipirona Sódica", 15.90);

        MvcResult createResult = mockMvc.perform(post("/api/v1/produto")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(createRequest)))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.id").isNumber())
                .andExpect(jsonPath("$.codigo").value("SFAR-001"))
                .andExpect(jsonPath("$.nome").value("Dipirona Sódica"))
                .andExpect(jsonPath("$.descricao").value("Analgésico e antipirético"))
                .andExpect(jsonPath("$.categoria").value("Medicamento"))
                .andExpect(jsonPath("$.unidadeMedida").value("FR"))
                .andExpect(jsonPath("$.valorUnitario").value(15.90))
                .andExpect(jsonPath("$.documentoRegistro").value("MAPA-12345"))
                .andExpect(jsonPath("$.ativo").value(true))
                .andReturn();

        JsonNode createdJson = objectMapper.readTree(createResult.getResponse().getContentAsString());
        long id = createdJson.get("id").asLong();

        mockMvc.perform(get("/api/v1/produto"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(1))
                .andExpect(jsonPath("$[0].codigo").value("SFAR-001"))
                .andExpect(jsonPath("$[0].ativo").value(true));

        mockMvc.perform(get("/api/v1/produto/{id}", id))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id").value(id))
                .andExpect(jsonPath("$.nome").value("Dipirona Sódica"));

        // Desativa pelo toggle da edição
        ProdutoRequest updateRequest = criarRequestValido("SFAR-001", "Dipirona Veterinária", 18.50);
        updateRequest.setDescricao("Atualizado");
        updateRequest.setAtivo(false);

        mockMvc.perform(patch("/api/v1/produto/{id}", id)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(updateRequest)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id").value(id))
                .andExpect(jsonPath("$.nome").value("Dipirona Veterinária"))
                .andExpect(jsonPath("$.descricao").value("Atualizado"))
                .andExpect(jsonPath("$.valorUnitario").value(18.50))
                .andExpect(jsonPath("$.ativo").value(false));

        // Reativa pelo toggle dedicado da listagem
        ProdutoStatusRequest reativar = new ProdutoStatusRequest();
        reativar.setAtivo(true);

        mockMvc.perform(patch("/api/v1/produto/{id}/ativo", id)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(reativar)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id").value(id))
                .andExpect(jsonPath("$.ativo").value(true));

        mockMvc.perform(delete("/api/v1/produto/{id}", id))
                .andExpect(status().isNoContent());

        mockMvc.perform(get("/api/v1/produto/{id}", id))
                .andExpect(status().isNotFound());
    }

    @Test
    @WithMockUser(roles = "SECRETARIO")
    void devePermitirCadastrarProdutoJaInativoECamposOpcionaisNulos() throws Exception {
        ProdutoRequest request = new ProdutoRequest();
        request.setCodigo("SFAR-002");
        request.setNome("Amostra Grátis");
        request.setDescricao(null);
        request.setCategoria("Insumo");
        request.setUnidadeMedida("UN");
        request.setValorUnitario(0.0);
        request.setDocumentoRegistro(null);
        request.setAtivo(false);

        mockMvc.perform(post("/api/v1/produto")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.codigo").value("SFAR-002"))
                .andExpect(jsonPath("$.descricao").doesNotExist())
                .andExpect(jsonPath("$.documentoRegistro").doesNotExist())
                .andExpect(jsonPath("$.valorUnitario").value(0.0))
                .andExpect(jsonPath("$.ativo").value(false));
    }

    @Test
    @WithMockUser(roles = "SECRETARIO")
    void devePesquisarProdutosPorTermoEStatusAtivo() throws Exception {
        salvarProdutoCompleto("MED-010", "Amoxicilina 500mg", "Antibiótico oral", "Medicamento", 22.0, true);
        salvarProdutoCompleto("INS-020", "Seringa Descartável", "Uso veterinário estéril", "Insumo", 1.5, true);
        salvarProdutoCompleto("MED-030", "Amoxicilina Injetável", "Lote suspenso", "Medicamento", 35.0, false);

        // Pesquisa por nome (case-insensitive)
        mockMvc.perform(get("/api/v1/produto").param("termo", "amoxi"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(2));

        // Pesquisa combinando termo e ativo=true
        mockMvc.perform(get("/api/v1/produto").param("termo", "amoxi").param("ativo", "true"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(1))
                .andExpect(jsonPath("$[0].codigo").value("MED-010"));

        // Pesquisa por código
        mockMvc.perform(get("/api/v1/produto").param("termo", "INS-020"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(1))
                .andExpect(jsonPath("$[0].nome").value("Seringa Descartável"));

        // Pesquisa por descrição
        mockMvc.perform(get("/api/v1/produto").param("termo", "estéril"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(1))
                .andExpect(jsonPath("$[0].codigo").value("INS-020"));

        // Filtro apenas por inativos
        mockMvc.perform(get("/api/v1/produto").param("ativo", "false"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(1))
                .andExpect(jsonPath("$[0].codigo").value("MED-030"));
    }

    @Test
    @WithMockUser(roles = "SECRETARIO")
    void deveValidarAlteracaoDeStatusQuandoPayloadInvalidoOuIdInexistente() throws Exception {
        Produto existente = salvarProdutoDireto("SFAR-ST", "Produto Status", 10.0);

        mockMvc.perform(patch("/api/v1/produto/{id}/ativo", existente.getId())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{}"))
                .andExpect(status().isBadRequest());

        ProdutoStatusRequest statusRequest = new ProdutoStatusRequest();
        statusRequest.setAtivo(false);

        mockMvc.perform(patch("/api/v1/produto/{id}/ativo", 999999L)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(statusRequest)))
                .andExpect(status().isNotFound());
    }

    @Test
    @WithMockUser(roles = "SECRETARIO")
    void deveRejeitarCodigoDuplicadoAoCriarEAtualizar() throws Exception {
        Produto primeiro = salvarProdutoDireto("SFAR-DUP", "Produto 1", 10.0);
        Produto segundo = salvarProdutoDireto("SFAR-OUTRO", "Produto 2", 20.0);

        ProdutoRequest duplicadoCreate = criarRequestValido("  SFAR-DUP  ", "Outro Nome", 12.0);
        mockMvc.perform(post("/api/v1/produto")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(duplicadoCreate)))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.message").value("Já existe um produto cadastrado com o código informado."));

        ProdutoRequest duplicadoUpdate = criarRequestValido(primeiro.getCodigo(), "Produto 2 Editado", 25.0);
        mockMvc.perform(patch("/api/v1/produto/{id}", segundo.getId())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(duplicadoUpdate)))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.message").value("Já existe um produto cadastrado com o código informado."));
    }

    @Test
    @WithMockUser(roles = "SECRETARIO")
    void deveRejeitarDadosInvalidosDeEntrada() throws Exception {
        ProdutoRequest semCodigo = criarRequestValido("   ", "Produto", 10.0);
        mockMvc.perform(post("/api/v1/produto")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(semCodigo)))
                .andExpect(status().isBadRequest());

        ProdutoRequest semNome = criarRequestValido("SFAR-100", "", 10.0);
        mockMvc.perform(post("/api/v1/produto")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(semNome)))
                .andExpect(status().isBadRequest());

        ProdutoRequest semCategoria = criarRequestValido("SFAR-101", "Produto", 10.0);
        semCategoria.setCategoria("");
        mockMvc.perform(post("/api/v1/produto")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(semCategoria)))
                .andExpect(status().isBadRequest());

        ProdutoRequest semUnidade = criarRequestValido("SFAR-102", "Produto", 10.0);
        semUnidade.setUnidadeMedida(" ");
        mockMvc.perform(post("/api/v1/produto")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(semUnidade)))
                .andExpect(status().isBadRequest());

        ProdutoRequest valorNegativo = criarRequestValido("SFAR-103", "Produto", -1.0);
        mockMvc.perform(post("/api/v1/produto")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(valorNegativo)))
                .andExpect(status().isBadRequest());

        ProdutoRequest valorNulo = criarRequestValido("SFAR-104", "Produto", null);
        mockMvc.perform(post("/api/v1/produto")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(valorNulo)))
                .andExpect(status().isBadRequest());
    }

    @Test
    void deveRejeitarRequisicaoSemAutenticacao() throws Exception {
        mockMvc.perform(get("/api/v1/produto"))
                .andExpect(status().isUnauthorized());
    }

    @Test
    @WithMockUser(roles = "MEDICO")
    void medicoPodeConsultarEPesquisarMasNaoPodeAlterarProduto() throws Exception {
        Produto existente = salvarProdutoDireto("SFAR-MED", "Soro", 9.0);
        ProdutoRequest request = criarRequestValido("SFAR-MED-2", "Outro", 5.0);
        ProdutoStatusRequest statusRequest = new ProdutoStatusRequest();
        statusRequest.setAtivo(false);

        mockMvc.perform(get("/api/v1/produto").param("termo", "Soro"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(1));

        mockMvc.perform(get("/api/v1/produto/{id}", existente.getId()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.codigo").value("SFAR-MED"));

        mockMvc.perform(post("/api/v1/produto")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isForbidden());

        mockMvc.perform(patch("/api/v1/produto/{id}", existente.getId())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isForbidden());

        mockMvc.perform(patch("/api/v1/produto/{id}/ativo", existente.getId())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(statusRequest)))
                .andExpect(status().isForbidden());

        mockMvc.perform(delete("/api/v1/produto/{id}", existente.getId()))
                .andExpect(status().isForbidden());
    }

    @Test
    @WithMockUser(roles = "TUTOR")
    void tutorNaoDeveTerAcessoAProduto() throws Exception {
        Produto existente = salvarProdutoDireto("SFAR-TUT", "Seringa", 2.0);
        ProdutoRequest request = criarRequestValido("SFAR-TUT-2", "Agulha", 1.0);
        ProdutoStatusRequest statusRequest = new ProdutoStatusRequest();
        statusRequest.setAtivo(false);

        mockMvc.perform(get("/api/v1/produto"))
                .andExpect(status().isForbidden());

        mockMvc.perform(get("/api/v1/produto/{id}", existente.getId()))
                .andExpect(status().isForbidden());

        mockMvc.perform(post("/api/v1/produto")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isForbidden());

        mockMvc.perform(patch("/api/v1/produto/{id}", existente.getId())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isForbidden());

        mockMvc.perform(patch("/api/v1/produto/{id}/ativo", existente.getId())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(statusRequest)))
                .andExpect(status().isForbidden());

        mockMvc.perform(delete("/api/v1/produto/{id}", existente.getId()))
                .andExpect(status().isForbidden());
    }

    @Test
    void bancoDeveAplicarConstraintsDeUnicidadeEValorNaoNegativo() {
        salvarProdutoDireto("SFAR-DB-1", "Produto Banco", 10.0);

        Produto duplicado = new Produto(0L, "SFAR-DB-1", "Outro", null, "Cat", "UN", 5.0, null, true);
        assertThatThrownBy(() -> produtoRepository.saveAndFlush(duplicado))
                .isInstanceOf(DataIntegrityViolationException.class);

        Produto negativo = new Produto(0L, "SFAR-DB-2", "Negativo", null, "Cat", "UN", -0.01, null, true);
        assertThatThrownBy(() -> produtoRepository.saveAndFlush(negativo))
                .isInstanceOf(DataIntegrityViolationException.class);

        assertThat(produtoRepository.findByCodigo("SFAR-DB-1")).isPresent();
    }

    private ProdutoRequest criarRequestValido(String codigo, String nome, Double valorUnitario) {
        ProdutoRequest request = new ProdutoRequest();
        request.setCodigo(codigo);
        request.setNome(nome);
        request.setDescricao("Analgésico e antipirético");
        request.setCategoria("Medicamento");
        request.setUnidadeMedida("FR");
        request.setValorUnitario(valorUnitario);
        request.setDocumentoRegistro("MAPA-12345");
        return request;
    }

    private Produto salvarProdutoDireto(String codigo, String nome, double valorUnitario) {
        return salvarProdutoCompleto(codigo, nome, null, "Medicamento", valorUnitario, true);
    }

    private Produto salvarProdutoCompleto(
            String codigo,
            String nome,
            String descricao,
            String categoria,
            double valorUnitario,
            boolean ativo) {
        Produto produto = new Produto();
        produto.setCodigo(codigo);
        produto.setNome(nome);
        produto.setDescricao(descricao);
        produto.setCategoria(categoria);
        produto.setUnidadeMedida("UN");
        produto.setValorUnitario(valorUnitario);
        produto.setAtivo(ativo);
        return produtoRepository.saveAndFlush(produto);
    }
}
