package br.edu.ufape.hvu.sfar.estoque;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.jwt;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.multipart;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.patch;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.math.BigDecimal;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.stream.Stream;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.mock.web.MockMultipartFile;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;
import org.springframework.test.web.servlet.request.RequestPostProcessor;
import org.testcontainers.containers.PostgreSQLContainer;
import org.testcontainers.junit.jupiter.Container;
import org.testcontainers.junit.jupiter.Testcontainers;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import br.edu.ufape.hvu.sfar.estoque.application.EstoqueService;
import br.edu.ufape.hvu.sfar.estoque.domain.AcessoFisicoRepository;
import br.edu.ufape.hvu.sfar.estoque.domain.Lote;
import br.edu.ufape.hvu.sfar.estoque.domain.LoteRepository;
import br.edu.ufape.hvu.sfar.estoque.domain.MovimentacaoEstoqueRepository;
import br.edu.ufape.hvu.sfar.estoque.domain.NotaEntradaRepository;
import br.edu.ufape.hvu.sfar.estoque.domain.SituacaoLote;
import br.edu.ufape.hvu.sfar.estoque.domain.TipoBaixaEspecial;
import br.edu.ufape.hvu.sfar.estoque.dto.AjusteInventarioRequest;
import br.edu.ufape.hvu.sfar.estoque.dto.AlterarSituacaoLoteRequest;
import br.edu.ufape.hvu.sfar.estoque.dto.AlterarValidadeLoteRequest;
import br.edu.ufape.hvu.sfar.estoque.dto.AtualizarNotaEntradaRequest;
import br.edu.ufape.hvu.sfar.estoque.dto.BaixaEspecialLoteRequest;
import br.edu.ufape.hvu.sfar.estoque.dto.ItemNotaEntradaRequest;
import br.edu.ufape.hvu.sfar.estoque.dto.RegistrarAcessoFisicoRequest;
import br.edu.ufape.hvu.sfar.estoque.dto.RegistrarEntradaAvulsaRequest;
import br.edu.ufape.hvu.sfar.estoque.dto.RegistrarNotaEntradaRequest;
import br.edu.ufape.hvu.sfar.farmaceutico.domain.Farmaceutico;
import br.edu.ufape.hvu.sfar.farmaceutico.domain.FarmaceuticoRepository;
import br.edu.ufape.hvu.sfar.fornecedor.domain.Fornecedor;
import br.edu.ufape.hvu.sfar.fornecedor.domain.FornecedorRepository;
import br.edu.ufape.hvu.sfar.produto.domain.Produto;
import br.edu.ufape.hvu.sfar.produto.domain.ProdutoRepository;
import br.edu.ufape.hvu.sfar.shared.domain.SfarDomainException;

@ActiveProfiles("test")
@Testcontainers
@SpringBootTest
@AutoConfigureMockMvc
class EstoqueIntegrationTest {

    private static final String FARMA_USER_ID = "kc-farma-estoque-it-001";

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
    private EstoqueService estoqueService;
    @Autowired
    private FarmaceuticoRepository farmaceuticoRepository;
    @Autowired
    private FornecedorRepository fornecedorRepository;
    @Autowired
    private ProdutoRepository produtoRepository;
    @Autowired
    private NotaEntradaRepository notaEntradaRepository;
    @Autowired
    private LoteRepository loteRepository;
    @Autowired
    private MovimentacaoEstoqueRepository movimentacaoRepository;
    @Autowired
    private AcessoFisicoRepository acessoFisicoRepository;

    @Value("${sfar.storage.nf-dir}")
    private String storageDir;

    private Fornecedor fornecedor;
    private Produto produto;

    @BeforeEach
    void prepararDados() {
        acessoFisicoRepository.deleteAll();
        movimentacaoRepository.deleteAll();
        loteRepository.deleteAll();
        notaEntradaRepository.deleteAll();
        produtoRepository.deleteAll();
        fornecedorRepository.deleteAll();
        farmaceuticoRepository.deleteAll();

        Farmaceutico farma = new Farmaceutico();
        farma.setNome("Dra. Fernanda SFAR");
        farma.setEmail("fernanda.sfar@hvu.edu.br");
        farma.setCpf("111.222.333-44");
        farma.setTelefone("(87) 99999-0001");
        farma.setCrf("CRF-PE 99001");
        farma.setUserId(FARMA_USER_ID);
        farmaceuticoRepository.save(farma);

        fornecedor = new Fornecedor();
        fornecedor.setNome("Distribuidora Vet Norte Ltda");
        fornecedor.setNomeFantasia("VetNorte");
        fornecedor.setCnpj("11222333000181");
        fornecedor.setContato("(87) 3764-0001");
        fornecedor.setEmail("vendas@vetnorte.com.br");
        fornecedor.setAtivo(true);
        fornecedor = fornecedorRepository.save(fornecedor);

        produto = new Produto();
        produto.setCodigo("MED-EST-001");
        produto.setNome("Dipirona Sódica 500mg/mL");
        produto.setDescricao("Analgésico injetável");
        produto.setCategoria("Medicamento");
        produto.setUnidadeMedida("FR");
        produto.setValorUnitario(14.50);
        produto.setControleEspecial(false);
        produto.setExigeReceituario(false);
        produto.setEstoqueMinimo(15);
        produto.setEstoqueMaximo(200);
        produto.setAtivo(true);
        produto = produtoRepository.save(produto);
    }

    private RequestPostProcessor farmaceuticoJwt() {
        return jwt()
                .jwt(j -> j.subject(FARMA_USER_ID))
                .authorities(new SimpleGrantedAuthority("ROLE_FARMACEUTICO"));
    }

    private RequestPostProcessor roleJwt(String role) {
        return jwt()
                .jwt(j -> j.subject("user-" + role.toLowerCase()))
                .authorities(new SimpleGrantedAuthority("ROLE_" + role));
    }

    @Test
    void fluxoCompletoNotaEntradaComPdfEstoqueAjusteBaixaEIndicadores() throws Exception {
        LocalDate hoje = LocalDate.now();
        RegistrarNotaEntradaRequest req = new RegistrarNotaEntradaRequest(
                fornecedor.getId(),
                "NF-IT-2026-01",
                "1",
                hoje.minusDays(2),
                hoje,
                new BigDecimal("435.00"),
                "23000.005555/2026-01",
                "Conferência técnica aprovada",
                "Recebido no almoxarifado central",
                List.of(new ItemNotaEntradaRequest(
                        produto.getId(),
                        "LOT-DIP-001",
                        "Lab Vet",
                        hoje.minusMonths(1),
                        hoje.plusDays(30),
                        30,
                        new BigDecimal("14.50"),
                        "Prateleira B1"
                ))
        );

        MockMultipartFile dadosPart = new MockMultipartFile(
                "dados",
                "",
                MediaType.APPLICATION_JSON_VALUE,
                objectMapper.writeValueAsBytes(req));
        byte[] pdfBytes = "%PDF-1.4\n%Nota Fiscal IT\n%%EOF".getBytes(StandardCharsets.US_ASCII);
        MockMultipartFile pdfPart = new MockMultipartFile(
                "arquivoPdf",
                "nf-it-2026-01.pdf",
                "application/pdf",
                pdfBytes);

        MvcResult nfRes = mockMvc.perform(multipart("/api/v1/sfar/notas-entrada")
                        .file(dadosPart)
                        .file(pdfPart)
                        .with(farmaceuticoJwt()))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.numeroNotaFiscal").value("NF-IT-2026-01"))
                .andExpect(jsonPath("$.possuiPdf").value(true))
                .andExpect(jsonPath("$.itens.length()").value(1))
                .andReturn();

        JsonNode nfJson = objectMapper.readTree(nfRes.getResponse().getContentAsString());
        long notaId = nfJson.get("id").asLong();
        long loteId = nfJson.get("itens").get(0).get("loteId").asLong();

        // Streaming do PDF salvo (com X-Frame-Options SAMEORIGIN para visualização embutida)
        mockMvc.perform(get("/api/v1/sfar/notas-entrada/{id}/pdf", notaId)
                        .with(farmaceuticoJwt()))
                .andExpect(status().isOk())
                .andExpect(content().contentType(MediaType.APPLICATION_PDF))
                .andExpect(header().string("X-Frame-Options", "SAMEORIGIN"))
                .andExpect(header().string("Content-Disposition", org.hamcrest.Matchers.containsString("inline")))
                .andExpect(content().bytes(pdfBytes));

        // Consulta de indicadores (lote vencendo em 30 dias -> entra em vencendo60Dias)
        mockMvc.perform(get("/api/v1/sfar/estoque/indicadores")
                        .with(farmaceuticoJwt()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.totalProdutosComLote").value(1))
                .andExpect(jsonPath("$.totalLotesAtivos").value(1))
                .andExpect(jsonPath("$.lotesVencendo60Dias").value(1))
                .andExpect(jsonPath("$.produtosAbaixoMinimo").value(0));

        // Ajuste de inventário (30 -> 20)
        mockMvc.perform(post("/api/v1/sfar/estoque/lotes/{id}/ajuste-inventario", loteId)
                        .with(farmaceuticoJwt())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(
                                new AjusteInventarioRequest(20, "Inventário cíclico", "10 frascos transferidos"))))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.quantidadeAtual").value(20));

        // Baixa especial por doação (20 -> 10, agora abaixo do estoque mínimo 15)
        mockMvc.perform(post("/api/v1/sfar/estoque/lotes/{id}/baixa-especial", loteId)
                        .with(farmaceuticoJwt())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(
                                new BaixaEspecialLoteRequest(TipoBaixaEspecial.DOACAO, 10, "Doação clínica", null))))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.quantidadeAtual").value(10))
                .andExpect(jsonPath("$.abaixoDoMinimo").value(true));

        // Alteração de situação para QUARENTENA
        mockMvc.perform(patch("/api/v1/sfar/estoque/lotes/{id}/situacao", loteId)
                        .with(farmaceuticoJwt())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(
                                new AlterarSituacaoLoteRequest(SituacaoLote.QUARENTENA, "Análise de qualidade"))))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.situacao").value("QUARENTENA"));

        // Trilha de movimentações deve registrar 3 eventos (ENTRADA_NOTA, AJUSTE_INVENTARIO, SAIDA_DOACAO)
        mockMvc.perform(get("/api/v1/sfar/estoque/movimentacoes")
                        .param("loteId", String.valueOf(loteId))
                        .with(farmaceuticoJwt()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(3));
    }

    @Test
    void deveGarantirConsistenciaSobConcorrenciaRealComLockPessimista() throws Exception {
        LocalDate hoje = LocalDate.now();
        var entrada = estoqueService.registrarEntradaAvulsa(
                new RegistrarEntradaAvulsaRequest(
                        produto.getId(),
                        "LOT-CONC-01",
                        "Lab Concorrente",
                        hoje.minusDays(5),
                        hoje.plusMonths(6),
                        10,
                        new BigDecimal("10.00"),
                        "Bancada C",
                        "Saldo inicial para teste de concorrência",
                        null
                ),
                FARMA_USER_ID);
        long loteId = entrada.loteId();

        int threads = 6;
        ExecutorService executor = Executors.newFixedThreadPool(threads);
        CountDownLatch ready = new CountDownLatch(threads);
        CountDownLatch start = new CountDownLatch(1);
        AtomicInteger sucessos = new AtomicInteger();
        AtomicInteger bloqueiosSaldo = new AtomicInteger();

        List<Future<?>> futures = new ArrayList<>();
        for (int i = 0; i < threads; i++) {
            final int idx = i;
            futures.add(executor.submit(() -> {
                ready.countDown();
                try {
                    start.await();
                    estoqueService.registrarBaixaEspecial(
                            loteId,
                            new BaixaEspecialLoteRequest(TipoBaixaEspecial.PERMUTA, 3, "Permuta #" + idx, null),
                            FARMA_USER_ID);
                    sucessos.incrementAndGet();
                } catch (SfarDomainException ex) {
                    bloqueiosSaldo.incrementAndGet();
                } catch (InterruptedException ex) {
                    Thread.currentThread().interrupt();
                }
            }));
        }

        ready.await();
        start.countDown();
        for (Future<?> f : futures) {
            f.get();
        }
        executor.shutdown();

        Lote loteFinal = loteRepository.findById(loteId).orElseThrow();
        assertThat(sucessos.get()).isEqualTo(3);
        assertThat(bloqueiosSaldo.get()).isEqualTo(3);
        assertThat(loteFinal.getQuantidadeAtual()).isEqualTo(1);
        assertThat(movimentacaoRepository.count()).isEqualTo(4L);
    }

    @Test
    void deveRegistrarEntradaESaidaDeAcessoFisico() throws Exception {
        MvcResult criado = mockMvc.perform(post("/api/v1/sfar/acessos-fisicos")
                        .with(farmaceuticoJwt())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(
                                new RegistrarAcessoFisicoRequest(
                                        "Marcos Técnico",
                                        "123.456.789-00",
                                        null,
                                        "Manutenção de refrigeração",
                                        "Dra. Fernanda SFAR",
                                        "Troca de termostato"
                                ))))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.nomeVisitante").value("Marcos Técnico"))
                .andExpect(jsonPath("$.dataHoraSaida").isEmpty())
                .andReturn();

        long id = objectMapper.readTree(criado.getResponse().getContentAsString()).get("id").asLong();

        mockMvc.perform(patch("/api/v1/sfar/acessos-fisicos/{id}/saida", id)
                        .with(farmaceuticoJwt())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.dataHoraSaida").isNotEmpty());

        mockMvc.perform(get("/api/v1/sfar/acessos-fisicos")
                        .param("termo", "Marcos")
                        .with(farmaceuticoJwt()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(1));
    }

    @Test
    void deveRejeitarCampoDesconhecidoComHttp400() throws Exception {
        String payloadInvalido = """
                {
                  "nomeVisitante": "Teste",
                  "cpf": "123.456.789-00",
                  "finalidade": "Visita",
                  "acompanhante": "Servidor",
                  "campoDesconhecido": "valorInvalido"
                }
                """;

        mockMvc.perform(post("/api/v1/sfar/acessos-fisicos")
                        .with(farmaceuticoJwt())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(payloadInvalido))
                .andExpect(status().isBadRequest());
    }

    @Test
    void deveLimparPdfNoRollbackTransacionalEAceitarPdfMaiorQue1Mb() throws Exception {
        // 1) Upload válido > 1.5 MB confirma configuração multipart de até 10 MB sem tocar em application.yml
        byte[] pdfGrande = new byte[1600 * 1024];
        byte[] header = "%PDF-1.4\n".getBytes(StandardCharsets.US_ASCII);
        System.arraycopy(header, 0, pdfGrande, 0, header.length);

        LocalDate hoje = LocalDate.now();
        RegistrarNotaEntradaRequest reqOk = new RegistrarNotaEntradaRequest(
                fornecedor.getId(),
                "NF-BIG-01",
                "1",
                hoje.minusDays(1),
                hoje,
                new BigDecimal("145.00"),
                null,
                "Ateste OK",
                null,
                List.of(new ItemNotaEntradaRequest(
                        produto.getId(), "LOT-BIG-01", "Lab A", null, hoje.plusMonths(6),
                        10, new BigDecimal("14.50"), null))
        );

        mockMvc.perform(multipart("/api/v1/sfar/notas-entrada")
                        .file(new MockMultipartFile("dados", "", MediaType.APPLICATION_JSON_VALUE,
                                objectMapper.writeValueAsBytes(reqOk)))
                        .file(new MockMultipartFile("arquivoPdf", "nf-big.pdf", "application/pdf", pdfGrande))
                        .with(farmaceuticoJwt()))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.possuiPdf").value(true));

        long arquivosAntes = contarArquivosPdfNoStorage();

        // 2) Produto inativo provoca rollback após salvar PDF -> PDF temporário deve ser removido do disco
        Produto inativo = new Produto();
        inativo.setCodigo("MED-INATIVO-RB");
        inativo.setNome("Produto Inativo Rollback");
        inativo.setCategoria("Medicamento");
        inativo.setUnidadeMedida("UN");
        inativo.setValorUnitario(5.0);
        inativo.setAtivo(false);
        inativo = produtoRepository.save(inativo);

        RegistrarNotaEntradaRequest reqFalha = new RegistrarNotaEntradaRequest(
                fornecedor.getId(),
                "NF-ROLLBACK-01",
                "1",
                hoje.minusDays(1),
                hoje,
                new BigDecimal("50.00"),
                null,
                "Ateste",
                null,
                List.of(new ItemNotaEntradaRequest(
                        inativo.getId(), "LOT-RB-01", "Lab RB", null, hoje.plusMonths(6),
                        10, new BigDecimal("5.00"), null))
        );

        mockMvc.perform(multipart("/api/v1/sfar/notas-entrada")
                        .file(new MockMultipartFile("dados", "", MediaType.APPLICATION_JSON_VALUE,
                                objectMapper.writeValueAsBytes(reqFalha)))
                        .file(new MockMultipartFile("arquivoPdf", "nf-rb.pdf", "application/pdf",
                                "%PDF-1.4\n%rollback\n%%EOF".getBytes(StandardCharsets.US_ASCII)))
                        .with(farmaceuticoJwt()))
                .andExpect(status().isBadRequest());

        assertThat(contarArquivosPdfNoStorage()).isEqualTo(arquivosAntes);
        assertThat(notaEntradaRepository.count()).isEqualTo(1L);

        // 3) Multipart sem parte obrigatória 'dados' retorna 400 em PT-BR (e não 500)
        mockMvc.perform(multipart("/api/v1/sfar/notas-entrada")
                        .file(new MockMultipartFile("arquivoPdf", "so-pdf.pdf", "application/pdf",
                                "%PDF-1.4\n%%EOF".getBytes(StandardCharsets.US_ASCII)))
                        .with(farmaceuticoJwt()))
                .andExpect(status().isBadRequest());
    }

    private long contarArquivosPdfNoStorage() throws Exception {
        Path dir = Paths.get(storageDir);
        if (!Files.exists(dir)) {
            return 0L;
        }
        try (Stream<Path> walk = Files.walk(dir)) {
            return walk.filter(Files::isRegularFile).count();
        }
    }

    @ParameterizedTest
    @ValueSource(strings = { "MEDICO", "SECRETARIO", "TUTOR", "PATOLOGISTA", "ADMIN_LAPA" })
    void perfisNaoFarmaceuticosDevemReceber403EmTodosOsEndpointsDeEstoque(String role) throws Exception {
        mockMvc.perform(get("/api/v1/sfar/notas-entrada").with(roleJwt(role)))
                .andExpect(status().isForbidden());
        mockMvc.perform(get("/api/v1/sfar/estoque/lotes").with(roleJwt(role)))
                .andExpect(status().isForbidden());
        mockMvc.perform(get("/api/v1/sfar/estoque/indicadores").with(roleJwt(role)))
                .andExpect(status().isForbidden());
        mockMvc.perform(get("/api/v1/sfar/estoque/movimentacoes").with(roleJwt(role)))
                .andExpect(status().isForbidden());
        mockMvc.perform(get("/api/v1/sfar/acessos-fisicos").with(roleJwt(role)))
                .andExpect(status().isForbidden());
        LocalDate hoje = LocalDate.now();
        RegistrarEntradaAvulsaRequest avulsaValida = new RegistrarEntradaAvulsaRequest(
                produto.getId(), "LOT-AUTH", "Lab", null, hoje.plusMonths(6),
                5, new BigDecimal("10.00"), null, "Teste 403", null);
        RegistrarAcessoFisicoRequest acessoValido = new RegistrarAcessoFisicoRequest(
                "Visitante", "123.456.789-00", null, "Visita", "Servidor", null);

        mockMvc.perform(post("/api/v1/sfar/estoque/lotes/entrada-avulsa")
                        .with(roleJwt(role))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(avulsaValida)))
                .andExpect(status().isForbidden());
        mockMvc.perform(post("/api/v1/sfar/acessos-fisicos")
                        .with(roleJwt(role))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(acessoValido)))
                .andExpect(status().isForbidden());
    }

    @Test
    void deveAtualizarCabecalhoDaNotaEntradaEValidarDuplicidadeEData() throws Exception {
        LocalDate hoje = LocalDate.now();
        RegistrarNotaEntradaRequest nf1 = new RegistrarNotaEntradaRequest(
                fornecedor.getId(), "NF-EDIT-01", "1", hoje.minusDays(2), hoje.minusDays(1),
                new BigDecimal("100.00"), "PROC-01", "Ateste inicial", "Obs inicial",
                List.of(new ItemNotaEntradaRequest(
                        produto.getId(), "LOT-ED-01", "Lab Ed", null, hoje.plusMonths(8),
                        10, new BigDecimal("10.00"), "Estante A")));
        MvcResult r1 = mockMvc.perform(multipart("/api/v1/sfar/notas-entrada")
                        .file(new MockMultipartFile("dados", "", MediaType.APPLICATION_JSON_VALUE,
                                objectMapper.writeValueAsBytes(nf1)))
                        .with(farmaceuticoJwt()))
                .andExpect(status().isCreated())
                .andReturn();
        long nota1Id = objectMapper.readTree(r1.getResponse().getContentAsString()).get("id").asLong();

        RegistrarNotaEntradaRequest nf2 = new RegistrarNotaEntradaRequest(
                fornecedor.getId(), "NF-EDIT-02", "1", hoje.minusDays(2), hoje.minusDays(1),
                new BigDecimal("200.00"), null, "Ateste 2", null,
                List.of(new ItemNotaEntradaRequest(
                        produto.getId(), "LOT-ED-02", "Lab Ed", null, hoje.plusMonths(8),
                        5, new BigDecimal("40.00"), "Estante B")));
        mockMvc.perform(multipart("/api/v1/sfar/notas-entrada")
                        .file(new MockMultipartFile("dados", "", MediaType.APPLICATION_JSON_VALUE,
                                objectMapper.writeValueAsBytes(nf2)))
                        .with(farmaceuticoJwt()))
                .andExpect(status().isCreated());

        // Edição válida do cabeçalho -> 200
        AtualizarNotaEntradaRequest updateOk = new AtualizarNotaEntradaRequest(
                fornecedor.getId(), "NF-EDIT-01-CORRIGIDA", "2", hoje.minusDays(3), hoje,
                new BigDecimal("125.50"), "PROC-999", "Ateste corrigido", "Observação corrigida");
        mockMvc.perform(patch("/api/v1/sfar/notas-entrada/{id}", nota1Id)
                        .with(farmaceuticoJwt())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(updateOk)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.numeroNotaFiscal").value("NF-EDIT-01-CORRIGIDA"))
                .andExpect(jsonPath("$.serie").value("2"))
                .andExpect(jsonPath("$.processoVinculado").value("PROC-999"))
                .andExpect(jsonPath("$.atesteTecnico").value("Ateste corrigido"))
                .andExpect(jsonPath("$.itens.length()").value(1));

        // Conflito com número+série da NF2 -> 400
        AtualizarNotaEntradaRequest updateDup = new AtualizarNotaEntradaRequest(
                fornecedor.getId(), "NF-EDIT-02", "1", hoje.minusDays(2), hoje,
                new BigDecimal("125.50"), null, "Ateste", null);
        mockMvc.perform(patch("/api/v1/sfar/notas-entrada/{id}", nota1Id)
                        .with(farmaceuticoJwt())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(updateDup)))
                .andExpect(status().isBadRequest());

        // Data de recebimento anterior à emissão -> 400
        AtualizarNotaEntradaRequest updateDataInvalida = new AtualizarNotaEntradaRequest(
                fornecedor.getId(), "NF-EDIT-03", "1", hoje, hoje.minusDays(1),
                new BigDecimal("125.50"), null, "Ateste", null);
        mockMvc.perform(patch("/api/v1/sfar/notas-entrada/{id}", nota1Id)
                        .with(farmaceuticoJwt())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(updateDataInvalida)))
                .andExpect(status().isBadRequest());

        // Médico não pode editar NF -> 403
        mockMvc.perform(patch("/api/v1/sfar/notas-entrada/{id}", nota1Id)
                        .with(roleJwt("MEDICO"))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(updateOk)))
                .andExpect(status().isForbidden());

        // Normalização em uppercase de numeroNotaFiscal e serie + proteção amigável contra exclusão com vínculos (400)
        AtualizarNotaEntradaRequest updateLower = new AtualizarNotaEntradaRequest(
                fornecedor.getId(), "nf-edit-lower", "s1", hoje.minusDays(2), hoje,
                new BigDecimal("125.50"), null, "Ateste", null);
        mockMvc.perform(patch("/api/v1/sfar/notas-entrada/{id}", nota1Id)
                        .with(farmaceuticoJwt())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(updateLower)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.numeroNotaFiscal").value("NF-EDIT-LOWER"))
                .andExpect(jsonPath("$.serie").value("S1"));

        mockMvc.perform(delete("/api/v1/sfar/produtos/{id}", produto.getId())
                        .with(farmaceuticoJwt()))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.message").value(org.hamcrest.Matchers.containsString("Inative-o")));

        mockMvc.perform(delete("/api/v1/sfar/fornecedores/{id}", fornecedor.getId())
                        .with(farmaceuticoJwt()))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.message").value(org.hamcrest.Matchers.containsString("Inative-o")));
    }

    @Test
    void deveAlterarDataDeValidadeDeLoteEResincronizarSituacao() throws Exception {
        LocalDate hoje = LocalDate.now();
        RegistrarEntradaAvulsaRequest avulsa = new RegistrarEntradaAvulsaRequest(
                produto.getId(), "LOT-VAL-EDIT", "Lab Val", null, hoje.plusMonths(6),
                10, new BigDecimal("10.00"), "Prateleira B", "Carga inicial", null);
        MvcResult criado = mockMvc.perform(post("/api/v1/sfar/estoque/lotes/entrada-avulsa")
                        .with(farmaceuticoJwt())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(avulsa)))
                .andExpect(status().isCreated())
                .andReturn();
        long loteId = objectMapper.readTree(criado.getResponse().getContentAsString()).get("loteId").asLong();

        // Corrige validade para o passado -> marca VENCIDO automaticamente
        mockMvc.perform(patch("/api/v1/sfar/estoque/lotes/{id}/validade", loteId)
                        .with(farmaceuticoJwt())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(
                                new AlterarValidadeLoteRequest(hoje.minusDays(2), "Erro de digitação na entrada"))))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.dataValidade").value(hoje.minusDays(2).toString()))
                .andExpect(jsonPath("$.situacao").value("VENCIDO"));

        // Corrige novamente para data futura -> reativa para DISPONIVEL
        mockMvc.perform(patch("/api/v1/sfar/estoque/lotes/{id}/validade", loteId)
                        .with(farmaceuticoJwt())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(
                                new AlterarValidadeLoteRequest(hoje.plusMonths(12), "Validade real da caixa conferida"))))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.dataValidade").value(hoje.plusMonths(12).toString()))
                .andExpect(jsonPath("$.situacao").value("DISPONIVEL"));

        // Sem justificativa -> 400
        mockMvc.perform(patch("/api/v1/sfar/estoque/lotes/{id}/validade", loteId)
                        .with(farmaceuticoJwt())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(
                                new AlterarValidadeLoteRequest(hoje.plusMonths(10), "   "))))
                .andExpect(status().isBadRequest());
    }

    @Test
    void deveControlarLoteFracionadoEmMlEntradaAjusteEBaixaEspecial() throws Exception {
        Produto dipironaMl = new Produto();
        dipironaMl.setCodigo("MED-ML-01");
        dipironaMl.setNome("Dipirona Fracionável 10mL");
        dipironaMl.setCategoria("Medicamento");
        dipironaMl.setUnidadeMedida("FR");
        dipironaMl.setValorUnitario(15.0);
        dipironaMl.setFracionavel(true);
        dipironaMl.setConteudoPorUnidade(new BigDecimal("10"));
        dipironaMl.setUnidadeConteudo("mL");
        dipironaMl.setEstoqueMinimo(2);
        dipironaMl.setAtivo(true);
        dipironaMl = produtoRepository.save(dipironaMl);

        LocalDate hoje = LocalDate.now();
        RegistrarEntradaAvulsaRequest entrada = new RegistrarEntradaAvulsaRequest(
                dipironaMl.getId(), "LOT-ML-01", "Lab Frac", hoje.minusDays(5),
                hoje.plusMonths(6), 3, new BigDecimal("15.00"), "G1", "Carga fracionada", null,
                new BigDecimal("10"), "mL");

        MvcResult criado = mockMvc.perform(post("/api/v1/sfar/estoque/lotes/entrada-avulsa")
                        .with(farmaceuticoJwt())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(entrada)))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.quantidadeAtual").value(3))
                .andExpect(jsonPath("$.conteudoPorUnidade").value(10))
                .andExpect(jsonPath("$.saldoTotalConteudo").value(30))
                .andReturn();
        long loteId = objectMapper.readTree(criado.getResponse().getContentAsString()).get("loteId").asLong();

        // Baixa especial fracionada: 5 mL -> 2 fechados + 5 mL abertos = 25 mL
        mockMvc.perform(post("/api/v1/sfar/estoque/lotes/{id}/baixa-especial", loteId)
                        .with(farmaceuticoJwt())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(
                                new BaixaEspecialLoteRequest(TipoBaixaEspecial.DESCARTE, new BigDecimal("5"), "Quebra parcial", null))))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.quantidadeAtual").value(2))
                .andExpect(jsonPath("$.conteudoAbertoAtual").value(5))
                .andExpect(jsonPath("$.saldoTotalConteudo").value(25));

        // Ajuste de inventário em frascos + mL abertos: 1 fechado + 3.5 mL abertos = 13.5 mL
        mockMvc.perform(post("/api/v1/sfar/estoque/lotes/{id}/ajuste-inventario", loteId)
                        .with(farmaceuticoJwt())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(
                                new AjusteInventarioRequest(1, "Conferência física", null, new BigDecimal("3.5"), new BigDecimal("10")))))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.quantidadeAtual").value(1))
                .andExpect(jsonPath("$.conteudoAbertoAtual").value(3.5))
                .andExpect(jsonPath("$.saldoTotalConteudo").value(13.5));
    }
}
