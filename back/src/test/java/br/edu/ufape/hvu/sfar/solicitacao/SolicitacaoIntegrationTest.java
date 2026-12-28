package br.edu.ufape.hvu.sfar.solicitacao;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.jwt;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import java.util.concurrent.atomic.AtomicInteger;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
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
import br.edu.ufape.hvu.model.Animal;
import br.edu.ufape.hvu.model.Medico;
import br.edu.ufape.hvu.model.enums.OrigemAnimal;
import br.edu.ufape.hvu.model.enums.TipoAnimal;
import br.edu.ufape.hvu.repository.AnimalRepository;
import br.edu.ufape.hvu.repository.MedicoRepository;
import br.edu.ufape.hvu.sfar.estoque.application.EstoqueService;
import br.edu.ufape.hvu.sfar.estoque.domain.Lote;
import br.edu.ufape.hvu.sfar.estoque.domain.LoteRepository;
import br.edu.ufape.hvu.sfar.estoque.domain.MovimentacaoEstoqueRepository;
import br.edu.ufape.hvu.sfar.estoque.domain.NotaEntradaRepository;
import br.edu.ufape.hvu.sfar.estoque.domain.TipoMovimentacao;
import br.edu.ufape.hvu.sfar.estoque.dto.RegistrarEntradaAvulsaRequest;
import br.edu.ufape.hvu.sfar.farmaceutico.domain.Farmaceutico;
import br.edu.ufape.hvu.sfar.farmaceutico.domain.FarmaceuticoRepository;
import br.edu.ufape.hvu.sfar.produto.domain.Produto;
import br.edu.ufape.hvu.sfar.produto.domain.ProdutoRepository;
import br.edu.ufape.hvu.sfar.shared.domain.SfarDomainException;
import br.edu.ufape.hvu.sfar.solicitacao.application.SolicitacaoService;
import br.edu.ufape.hvu.sfar.solicitacao.domain.DispensacaoItemRepository;
import br.edu.ufape.hvu.sfar.solicitacao.domain.HistoricoSolicitacaoRepository;
import br.edu.ufape.hvu.sfar.solicitacao.domain.ItemSolicitacaoRepository;
import br.edu.ufape.hvu.sfar.solicitacao.domain.ProtocoloContadorRepository;
import br.edu.ufape.hvu.sfar.solicitacao.domain.Solicitacao;
import br.edu.ufape.hvu.sfar.solicitacao.domain.SolicitacaoRepository;
import br.edu.ufape.hvu.sfar.solicitacao.domain.StatusSolicitacao;
import br.edu.ufape.hvu.sfar.solicitacao.dto.AbrirSolicitacaoGeralRequest;
import br.edu.ufape.hvu.sfar.solicitacao.dto.CancelarSolicitacaoRequest;
import br.edu.ufape.hvu.sfar.solicitacao.dto.ConfirmarEntregaRequest;
import br.edu.ufape.hvu.sfar.solicitacao.dto.DispensarItemRequest;
import br.edu.ufape.hvu.sfar.solicitacao.dto.DispensarSolicitacaoRequest;
import br.edu.ufape.hvu.sfar.solicitacao.dto.IniciarAnaliseRequest;
import br.edu.ufape.hvu.sfar.solicitacao.dto.ItemSolicitacaoCreateRequest;
import br.edu.ufape.hvu.sfar.solicitacao.dto.PacienteAvulsoDados;
import br.edu.ufape.hvu.sfar.solicitacao.dto.ProrrogarRetiradaRequest;

@ActiveProfiles("test")
@Testcontainers
@SpringBootTest
@AutoConfigureMockMvc
class SolicitacaoIntegrationTest {

    private static final String FARMA_USER_ID = "kc-farma-sol-it-001";
    private static final String MEDICO_A_USER_ID = "kc-medico-sol-it-a";
    private static final String MEDICO_B_USER_ID = "kc-medico-sol-it-b";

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
    private SolicitacaoService solicitacaoService;
    @Autowired
    private EstoqueService estoqueService;
    @Autowired
    private FarmaceuticoRepository farmaceuticoRepository;
    @Autowired
    private MedicoRepository medicoRepository;
    @Autowired
    private AnimalRepository animalRepository;
    @Autowired
    private ProdutoRepository produtoRepository;
    @Autowired
    private LoteRepository loteRepository;
    @Autowired
    private NotaEntradaRepository notaEntradaRepository;
    @Autowired
    private MovimentacaoEstoqueRepository movimentacaoRepository;
    @Autowired
    private SolicitacaoRepository solicitacaoRepository;
    @Autowired
    private ItemSolicitacaoRepository itemSolicitacaoRepository;
    @Autowired
    private DispensacaoItemRepository dispensacaoItemRepository;
    @Autowired
    private HistoricoSolicitacaoRepository historicoSolicitacaoRepository;
    @Autowired
    private ProtocoloContadorRepository protocoloContadorRepository;

    private Produto produtoComum;
    private Produto produtoControlado;
    private Lote loteComum;
    private Lote loteControlado;
    private Animal animal;

    @BeforeEach
    void prepararDados() {
        historicoSolicitacaoRepository.deleteAll();
        dispensacaoItemRepository.deleteAll();
        itemSolicitacaoRepository.deleteAll();
        solicitacaoRepository.deleteAll();
        protocoloContadorRepository.deleteAll();
        movimentacaoRepository.deleteAll();
        loteRepository.deleteAll();
        notaEntradaRepository.deleteAll();
        produtoRepository.deleteAll();
        animalRepository.deleteAll();
        medicoRepository.deleteAll();
        farmaceuticoRepository.deleteAll();

        Farmaceutico farma = new Farmaceutico();
        farma.setNome("Dra. Fernanda Farmacêutica");
        farma.setEmail("fernanda.sol@hvu.edu.br");
        farma.setCpf("111.222.333-44");
        farma.setTelefone("(87) 99999-1001");
        farma.setCrf("CRF-PE 77100");
        farma.setUserId(FARMA_USER_ID);
        farmaceuticoRepository.save(farma);

        Medico medicoA = new Medico();
        medicoA.setNome("Dr. Carlos Alberto");
        medicoA.setEmail("carlos.sol@hvu.edu.br");
        medicoA.setCpf("222.333.444-55");
        medicoA.setTelefone("(87) 99999-2001");
        medicoA.setCrmv("CRMV-PE 1001");
        medicoA.setUserId(MEDICO_A_USER_ID);
        medicoA.setDeleted(false);
        medicoRepository.save(medicoA);

        Medico medicoB = new Medico();
        medicoB.setNome("Dra. Mariana Costa");
        medicoB.setEmail("mariana.sol@hvu.edu.br");
        medicoB.setCpf("333.444.555-66");
        medicoB.setTelefone("(87) 99999-2002");
        medicoB.setCrmv("CRMV-PE 1002");
        medicoB.setUserId(MEDICO_B_USER_ID);
        medicoB.setDeleted(false);
        medicoRepository.save(medicoB);

        animal = new Animal();
        animal.setNome("Thor");
        animal.setSexo("Macho");
        animal.setOrigemAnimal(OrigemAnimal.HVU);
        animal.setTipo(TipoAnimal.COMUM);
        animal.setCodigoProntuario("042");
        animal = animalRepository.save(animal);

        produtoComum = new Produto();
        produtoComum.setCodigo("MED-SOL-01");
        produtoComum.setNome("Dipirona Sódica 500mg/mL");
        produtoComum.setCategoria("Medicamento");
        produtoComum.setUnidadeMedida("FR");
        produtoComum.setValorUnitario(12.00);
        produtoComum.setControleEspecial(false);
        produtoComum.setExigeReceituario(false);
        produtoComum.setEstoqueMinimo(5);
        produtoComum.setAtivo(true);
        produtoComum = produtoRepository.save(produtoComum);

        produtoControlado = new Produto();
        produtoControlado.setCodigo("CTR-SOL-01");
        produtoControlado.setNome("Cloridrato de Tramadol 50mg/mL");
        produtoControlado.setCategoria("Medicamento Controlado");
        produtoControlado.setUnidadeMedida("AMP");
        produtoControlado.setValorUnitario(22.00);
        produtoControlado.setControleEspecial(true);
        produtoControlado.setExigeReceituario(true);
        produtoControlado.setEstoqueMinimo(3);
        produtoControlado.setAtivo(true);
        produtoControlado = produtoRepository.save(produtoControlado);

        LocalDate hoje = LocalDate.now();
        var entComum = estoqueService.registrarEntradaAvulsa(
                new RegistrarEntradaAvulsaRequest(
                        produtoComum.getId(), "LOT-DIP-A1", "LabVet", hoje.minusDays(10),
                        hoje.plusMonths(8), 20, new BigDecimal("12.00"), "A1", "Saldo inicial IT", null),
                FARMA_USER_ID);
        loteComum = loteRepository.findById(entComum.loteId()).orElseThrow();

        var entCtrl = estoqueService.registrarEntradaAvulsa(
                new RegistrarEntradaAvulsaRequest(
                        produtoControlado.getId(), "LOT-TRA-C1", "LabCtrl", hoje.minusDays(10),
                        hoje.plusMonths(8), 10, new BigDecimal("22.00"), "Cofre", "Saldo controlado IT", null),
                FARMA_USER_ID);
        loteControlado = loteRepository.findById(entCtrl.loteId()).orElseThrow();
    }

    private RequestPostProcessor farmaJwt() {
        return jwt().jwt(j -> j.subject(FARMA_USER_ID))
                .authorities(new SimpleGrantedAuthority("ROLE_FARMACEUTICO"));
    }

    private RequestPostProcessor medicoJwt(String subject) {
        return jwt().jwt(j -> j.subject(subject))
                .authorities(new SimpleGrantedAuthority("ROLE_MEDICO"));
    }

    private RequestPostProcessor roleJwt(String role) {
        return jwt().jwt(j -> j.subject("user-" + role.toLowerCase()))
                .authorities(new SimpleGrantedAuthority("ROLE_" + role));
    }

    @Test
    void fluxoCompletoSolicitacaoGeralDispensacaoSeparacaoControladosProrrogacaoEntregaRecebimentoEOcultacaoDeEstoqueParaMedico()
            throws Exception {
        // 1. Médico pesquisa animal e confirma que solicitação GERAL rejeita produto controlado (HTTP 400)
        mockMvc.perform(get("/api/v1/sfar/solicitacoes/animais")
                        .param("termo", "Thor")
                        .with(medicoJwt(MEDICO_A_USER_ID)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(1))
                .andExpect(jsonPath("$[0].codigoProntuario").value("042"));

        AbrirSolicitacaoGeralRequest reqMistaInvalida = new AbrirSolicitacaoGeralRequest(
                animal.getId(),
                List.of(
                        new ItemSolicitacaoCreateRequest(produtoComum.getId(), 4, "Uso clínico"),
                        new ItemSolicitacaoCreateRequest(produtoControlado.getId(), 2, "Analgesia")
                ),
                "Mistura inválida", null, null
        );
        mockMvc.perform(post("/api/v1/sfar/solicitacoes/geral")
                        .with(medicoJwt(MEDICO_A_USER_ID))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(reqMistaInvalida)))
                .andExpect(status().isBadRequest());

        AbrirSolicitacaoGeralRequest req = new AbrirSolicitacaoGeralRequest(
                animal.getId(),
                List.of(new ItemSolicitacaoCreateRequest(produtoComum.getId(), 4, "Uso clínico")),
                "Paciente pós-operatório",
                "Urgência assistencial",
                null
        );

        MvcResult criadaRes = mockMvc.perform(post("/api/v1/sfar/solicitacoes/geral")
                        .with(medicoJwt(MEDICO_A_USER_ID))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(req)))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.numeroProtocolo").value(org.hamcrest.Matchers.startsWith("SFAR-")))
                .andExpect(jsonPath("$.status").value("ABERTA"))
                .andExpect(jsonPath("$.dataCriacao").isNotEmpty())
                .andExpect(jsonPath("$.dataHoraOcorrencia").value(org.hamcrest.Matchers.nullValue()))
                .andExpect(jsonPath("$.animal.nome").value("Thor"))
                .andExpect(jsonPath("$.itens.length()").value(1))
                // Regra crítica: médico NUNCA recebe saldo de estoque nem média histórica
                .andExpect(jsonPath("$.itens[0].saldoDisponivelEstoque").value(org.hamcrest.Matchers.nullValue()))
                .andExpect(jsonPath("$.itens[0].mediaHistoricaMedico").value(org.hamcrest.Matchers.nullValue()))
                .andReturn();

        JsonNode criadaJson = objectMapper.readTree(criadaRes.getResponse().getContentAsString());
        long solId = criadaJson.get("id").asLong();
        long itemComumId = criadaJson.get("itens").get(0).get("id").asLong();

        // 2. Repetir solicitação anterior retorna os itens da última requisição do médico
        mockMvc.perform(get("/api/v1/sfar/solicitacoes/minhas/ultima")
                        .with(medicoJwt(MEDICO_A_USER_ID)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.numeroProtocoloOrigem").value(criadaJson.get("numeroProtocolo").asText()))
                .andExpect(jsonPath("$.itens.length()").value(1));

        // 3. Outro médico (Médico B) recebe 403 ao tentar acessar ou operar solicitação do Médico A
        mockMvc.perform(get("/api/v1/sfar/solicitacoes/minhas/{id}", solId)
                        .with(medicoJwt(MEDICO_B_USER_ID)))
                .andExpect(status().isForbidden());
        mockMvc.perform(post("/api/v1/sfar/solicitacoes/{id}/cancelar-medico", solId)
                        .with(medicoJwt(MEDICO_B_USER_ID))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(new CancelarSolicitacaoRequest("Tentativa indevida"))))
                .andExpect(status().isForbidden());

        // 4. Farmacêutico consulta indicadores, vê saldo disponível no detalhe e inicia análise
        mockMvc.perform(get("/api/v1/sfar/solicitacoes/indicadores").with(farmaJwt()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.abertas").value(1));

        mockMvc.perform(get("/api/v1/sfar/solicitacoes/{id}", solId).with(farmaJwt()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.itens[0].saldoDisponivelEstoque").value(20));

        mockMvc.perform(post("/api/v1/sfar/solicitacoes/{id}/iniciar-analise", solId)
                        .with(farmaJwt())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(new IniciarAnaliseRequest("Conferindo prescrição"))))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("EM_ANALISE"));

        // 5. Dispensação completa do pedido geral
        DispensarSolicitacaoRequest dispCompleta = new DispensarSolicitacaoRequest(
                List.of(new DispensarItemRequest(itemComumId, loteComum.getId(), 4, null)),
                "Separado na bancada 2"
        );
        mockMvc.perform(post("/api/v1/sfar/solicitacoes/{id}/dispensar", solId)
                        .with(farmaJwt())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(dispCompleta)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("DISPONIVEL_PARA_RETIRADA"))
                .andExpect(jsonPath("$.dataLimiteRetirada").isNotEmpty());

        assertThat(loteRepository.findById(loteComum.getId()).orElseThrow().getQuantidadeAtual()).isEqualTo(16);
        assertThat(movimentacaoRepository.findAll().stream()
                .filter(m -> m.getTipoMovimentacao() == TipoMovimentacao.SAIDA_DISPENSACAO).count()).isEqualTo(1L);

        // 6. Prorrogação de retirada (+4 dias úteis)
        mockMvc.perform(post("/api/v1/sfar/solicitacoes/{id}/prorrogar-retirada", solId)
                        .with(farmaJwt())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(
                                new ProrrogarRetiradaRequest("Médico em procedimento cirúrgico prolongado"))))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.prorrogacoesRetirada").value(1));

        // 7. Farmacêutico confirma entrega e Médico confirma recebimento -> CONCLUIDA
        mockMvc.perform(post("/api/v1/sfar/solicitacoes/{id}/confirmar-entrega", solId)
                        .with(farmaJwt())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(new ConfirmarEntregaRequest("Retirado no balcão"))))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.entregueEm").isNotEmpty());

        mockMvc.perform(post("/api/v1/sfar/solicitacoes/{id}/confirmar-recebimento", solId)
                        .with(medicoJwt(MEDICO_A_USER_ID))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(new ConfirmarEntregaRequest("Tudo conferido"))))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("CONCLUIDA"))
                .andExpect(jsonPath("$.historico.length()").value(6));

        // 8. Controlados em pedido próprio exige receituário na dispensação
        MvcResult ctrlRes = mockMvc.perform(post("/api/v1/sfar/solicitacoes/controlados")
                        .with(medicoJwt(MEDICO_A_USER_ID))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(new AbrirSolicitacaoGeralRequest(
                                animal.getId(),
                                List.of(new ItemSolicitacaoCreateRequest(produtoControlado.getId(), 2, "Analgesia")),
                                "Controle especial", null, null))))
                .andExpect(status().isCreated())
                .andReturn();
        JsonNode ctrlJson = objectMapper.readTree(ctrlRes.getResponse().getContentAsString());
        long ctrlSolId = ctrlJson.get("id").asLong();
        long itemControladoId = ctrlJson.get("itens").get(0).get("id").asLong();

        mockMvc.perform(post("/api/v1/sfar/solicitacoes/{id}/iniciar-analise", ctrlSolId)
                        .with(farmaJwt())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{}"))
                .andExpect(status().isOk());

        DispensarSolicitacaoRequest semReceituario = new DispensarSolicitacaoRequest(
                List.of(new DispensarItemRequest(itemControladoId, loteControlado.getId(), 2, null)),
                "Tentativa sem receituário"
        );
        mockMvc.perform(post("/api/v1/sfar/solicitacoes/{id}/dispensar", ctrlSolId)
                        .with(farmaJwt())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(semReceituario)))
                .andExpect(status().isBadRequest());

        DispensarSolicitacaoRequest comReceituario = new DispensarSolicitacaoRequest(
                List.of(new DispensarItemRequest(itemControladoId, loteControlado.getId(), 2, "REC-344-2026-009")),
                "Separado com receita"
        );
        mockMvc.perform(post("/api/v1/sfar/solicitacoes/{id}/dispensar", ctrlSolId)
                        .with(farmaJwt())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(comReceituario)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.itens[0].dispensacoes[0].numeroReceituario").value("REC-344-2026-009"));
        assertThat(loteRepository.findById(loteControlado.getId()).orElseThrow().getQuantidadeAtual()).isEqualTo(8);
    }

    @Test
    void deveDetectarAlertaDeReservaPessoalAcimaDaMediaHistorica() throws Exception {
        // Primeira solicitação: 2 unidades (cria histórico do médico)
        AbrirSolicitacaoGeralRequest primeira = new AbrirSolicitacaoGeralRequest(
                null,
                List.of(new ItemSolicitacaoCreateRequest(produtoComum.getId(), 2, null)),
                "Histórico base", null, null);
        mockMvc.perform(post("/api/v1/sfar/solicitacoes/geral")
                        .with(medicoJwt(MEDICO_A_USER_ID))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(primeira)))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.alertaReservaPessoal").value(false));

        // Segunda solicitação: 10 unidades (> 1.5x média 2 e diferença >= 2) -> alerta ativado
        AbrirSolicitacaoGeralRequest segunda = new AbrirSolicitacaoGeralRequest(
                null,
                List.of(new ItemSolicitacaoCreateRequest(produtoComum.getId(), 10, null)),
                "Demanda extraordinária", null, "Mutirão clínico");
        MvcResult res = mockMvc.perform(post("/api/v1/sfar/solicitacoes/geral")
                        .with(medicoJwt(MEDICO_A_USER_ID))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(segunda)))
                .andExpect(status().isCreated())
                .andReturn();

        long id2 = objectMapper.readTree(res.getResponse().getContentAsString()).get("id").asLong();

        // Farmacêutico visualiza o alerta e a média histórica
        mockMvc.perform(get("/api/v1/sfar/solicitacoes/{id}", id2).with(farmaJwt()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.alertaReservaPessoal").value(true))
                .andExpect(jsonPath("$.itens[0].acimaMediaHistorica").value(true))
                .andExpect(jsonPath("$.itens[0].mediaHistoricaMedico").value(2.0));
    }

    @Test
    void cancelamentoPeloFarmaceuticoEVencimentoAutomaticoDevemEstornarSaldoAoEstoque() throws Exception {
        // Caso 1: Cancelamento pelo farmacêutico após dispensação estorna saldo
        var sol1 = solicitacaoService.abrirSolicitacaoGeral(
                new AbrirSolicitacaoGeralRequest(null,
                        List.of(new ItemSolicitacaoCreateRequest(produtoComum.getId(), 5, null)),
                        "Teste cancelamento", null, null),
                MEDICO_A_USER_ID);
        long item1Id = sol1.itens().get(0).id();
        solicitacaoService.iniciarAnalise(sol1.id(), new IniciarAnaliseRequest("Em análise"), FARMA_USER_ID);
        solicitacaoService.dispensarItens(
                sol1.id(),
                new DispensarSolicitacaoRequest(
                        List.of(new DispensarItemRequest(item1Id, loteComum.getId(), 5, null)),
                        null),
                FARMA_USER_ID);
        assertThat(loteRepository.findById(loteComum.getId()).orElseThrow().getQuantidadeAtual()).isEqualTo(15);

        mockMvc.perform(post("/api/v1/sfar/solicitacoes/{id}/cancelar-farmaceutico", sol1.id())
                        .with(farmaJwt())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(new CancelarSolicitacaoRequest("Prescrição cancelada"))))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("CANCELADA"));

        assertThat(loteRepository.findById(loteComum.getId()).orElseThrow().getQuantidadeAtual()).isEqualTo(20);
        assertThat(dispensacaoItemRepository.findAllBySolicitacaoIdWithDetalhes(sol1.id()))
                .allSatisfy(d -> assertThat(d.isEstornada()).isTrue());

        // Caso 2: Rotina automática de vencimento de prazo de retirada estorna saldo
        var sol2 = solicitacaoService.abrirSolicitacaoGeral(
                new AbrirSolicitacaoGeralRequest(null,
                        List.of(new ItemSolicitacaoCreateRequest(produtoComum.getId(), 6, null)),
                        "Teste vencimento", null, null),
                MEDICO_A_USER_ID);
        long item2Id = sol2.itens().get(0).id();
        solicitacaoService.iniciarAnalise(sol2.id(), new IniciarAnaliseRequest("Em análise"), FARMA_USER_ID);
        solicitacaoService.dispensarItens(
                sol2.id(),
                new DispensarSolicitacaoRequest(
                        List.of(new DispensarItemRequest(item2Id, loteComum.getId(), 6, null)),
                        null),
                FARMA_USER_ID);
        assertThat(loteRepository.findById(loteComum.getId()).orElseThrow().getQuantidadeAtual()).isEqualTo(14);

        // Retroage dataLimiteRetirada para simular expiração
        Solicitacao entidade = solicitacaoRepository.findById(sol2.id()).orElseThrow();
        entidade.setDataLimiteRetirada(LocalDateTime.now().minusHours(2));
        solicitacaoRepository.save(entidade);

        int processadas = solicitacaoService.processarVencidasNaoRetiradas();
        assertThat(processadas).isEqualTo(1);
        assertThat(solicitacaoRepository.findById(sol2.id()).orElseThrow().getStatus())
                .isEqualTo(StatusSolicitacao.VENCIDA_NAO_RETIRADA);
        assertThat(loteRepository.findById(loteComum.getId()).orElseThrow().getQuantidadeAtual()).isEqualTo(20);
    }

    @Test
    void deveGarantirConsistenciaSobDispensacaoConcorrenteComLockPessimista() throws Exception {
        // Cria 5 solicitações distintas pedindo 6 unidades cada (total 30 > saldo 20 do loteComum)
        List<Long> solIds = new ArrayList<>();
        List<Long> itemIds = new ArrayList<>();
        for (int i = 0; i < 5; i++) {
            var sol = solicitacaoService.abrirSolicitacaoGeral(
                    new AbrirSolicitacaoGeralRequest(null,
                            List.of(new ItemSolicitacaoCreateRequest(produtoComum.getId(), 6, null)),
                            "Concorrência #" + i, null, null),
                    MEDICO_A_USER_ID);
            solicitacaoService.iniciarAnalise(sol.id(), null, FARMA_USER_ID);
            solIds.add(sol.id());
            itemIds.add(sol.itens().get(0).id());
        }

        ExecutorService executor = Executors.newFixedThreadPool(5);
        CountDownLatch ready = new CountDownLatch(5);
        CountDownLatch start = new CountDownLatch(1);
        AtomicInteger sucessos = new AtomicInteger();
        AtomicInteger bloqueiosSaldo = new AtomicInteger();

        List<Future<?>> futures = new ArrayList<>();
        for (int i = 0; i < 5; i++) {
            final long sId = solIds.get(i);
            final long iId = itemIds.get(i);
            futures.add(executor.submit(() -> {
                ready.countDown();
                try {
                    start.await();
                    solicitacaoService.dispensarItens(
                            sId,
                            new DispensarSolicitacaoRequest(
                                    List.of(new DispensarItemRequest(iId, loteComum.getId(), 6, null)),
                                    null),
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

        // 20 / 6 = 3 sucessos (18 consumidos, saldo final 2) e 2 bloqueios por saldo insuficiente
        assertThat(sucessos.get()).isEqualTo(3);
        assertThat(bloqueiosSaldo.get()).isEqualTo(2);
        assertThat(loteRepository.findById(loteComum.getId()).orElseThrow().getQuantidadeAtual()).isEqualTo(2);
    }

    @Test
    void deveRejeitarCampoDesconhecidoComHttp400() throws Exception {
        String jsonInvalido = """
                {
                  "observacoesMedico": "Teste",
                  "campoInexistente": true,
                  "itens": [{"produtoId": %d, "quantidadeSolicitada": 1}]
                }
                """.formatted(produtoComum.getId());

        mockMvc.perform(post("/api/v1/sfar/solicitacoes/geral")
                        .with(medicoJwt(MEDICO_A_USER_ID))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(jsonInvalido))
                .andExpect(status().isBadRequest());
    }

    @ParameterizedTest
    @ValueSource(strings = { "SECRETARIO", "TUTOR", "PATOLOGISTA", "ADMIN_LAPA" })
    void perfisSemAcessoSfarDevemReceber403EmTodosOsEndpointsDeSolicitacoes(String role) throws Exception {
        AbrirSolicitacaoGeralRequest reqValida = new AbrirSolicitacaoGeralRequest(
                null,
                List.of(new ItemSolicitacaoCreateRequest(produtoComum.getId(), 1, null)),
                "Teste", null, null);

        mockMvc.perform(get("/api/v1/sfar/solicitacoes/expediente").with(roleJwt(role)))
                .andExpect(status().isForbidden());
        mockMvc.perform(get("/api/v1/sfar/solicitacoes/animais").with(roleJwt(role)))
                .andExpect(status().isForbidden());
        mockMvc.perform(get("/api/v1/sfar/solicitacoes/minhas").with(roleJwt(role)))
                .andExpect(status().isForbidden());
        mockMvc.perform(post("/api/v1/sfar/solicitacoes/geral")
                        .with(roleJwt(role))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(reqValida)))
                .andExpect(status().isForbidden());
        mockMvc.perform(get("/api/v1/sfar/solicitacoes").with(roleJwt(role)))
                .andExpect(status().isForbidden());
        mockMvc.perform(get("/api/v1/sfar/solicitacoes/indicadores").with(roleJwt(role)))
                .andExpect(status().isForbidden());
    }

    @Test
    void deveSepararPermissoesEntreMedicoEFarmaceuticoCom403Cruzado() throws Exception {
        AbrirSolicitacaoGeralRequest reqValida = new AbrirSolicitacaoGeralRequest(
                null,
                List.of(new ItemSolicitacaoCreateRequest(produtoComum.getId(), 1, null)),
                "Teste", null, null);

        // Médico não acessa endpoints exclusivos do farmacêutico
        mockMvc.perform(get("/api/v1/sfar/solicitacoes").with(medicoJwt(MEDICO_A_USER_ID)))
                .andExpect(status().isForbidden());
        mockMvc.perform(get("/api/v1/sfar/solicitacoes/indicadores").with(medicoJwt(MEDICO_A_USER_ID)))
                .andExpect(status().isForbidden());
        mockMvc.perform(get("/api/v1/sfar/solicitacoes/medicos").with(medicoJwt(MEDICO_A_USER_ID)))
                .andExpect(status().isForbidden());

        // Farmacêutico não acessa endpoints exclusivos do médico
        mockMvc.perform(get("/api/v1/sfar/solicitacoes/minhas").with(farmaJwt()))
                .andExpect(status().isForbidden());
        mockMvc.perform(post("/api/v1/sfar/solicitacoes/geral")
                        .with(farmaJwt())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(reqValida)))
                .andExpect(status().isForbidden());
    }

    @Test
    void deveRegistrarBuscarERepetirSolicitacaoComPacienteAvulsoSemAnimalCadastrado() throws Exception {
        AbrirSolicitacaoGeralRequest reqAvulso = new AbrirSolicitacaoGeralRequest(
                null,
                List.of(new ItemSolicitacaoCreateRequest(produtoComum.getId(), 2, "Material para necropsia")),
                "Sem vínculo com cadastro de tutor/animal",
                null,
                null,
                "Patologia / Necropsia",
                "Canino SRD sem tutor — Necropsia #42"
        );

        mockMvc.perform(post("/api/v1/sfar/solicitacoes/geral")
                        .with(medicoJwt(MEDICO_A_USER_ID))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(reqAvulso)))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.animal").doesNotExist())
                .andExpect(jsonPath("$.pacienteAvulso").value("Canino SRD sem tutor — Necropsia #42"))
                .andExpect(jsonPath("$.setor").value("Patologia / Necropsia"));

        // Busca pelo termo do paciente avulso funciona na listagem do farmacêutico
        mockMvc.perform(get("/api/v1/sfar/solicitacoes")
                        .with(farmaJwt())
                        .param("termo", "Necropsia #42"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(1))
                .andExpect(jsonPath("$[0].animalNome").value("Canino SRD sem tutor — Necropsia #42"));

        // Repetir última solicitação retorna pacienteAvulso preenchido
        mockMvc.perform(get("/api/v1/sfar/solicitacoes/minhas/ultima")
                        .with(medicoJwt(MEDICO_A_USER_ID))
                        .param("categoria", "GERAL"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.animalId").doesNotExist())
                .andExpect(jsonPath("$.pacienteAvulso").value("Canino SRD sem tutor — Necropsia #42"));

        // Paciente avulso estruturado (peso, espécie, alergias) + endpoint /setores
        PacienteAvulsoDados dadosAvulso = new PacienteAvulsoDados(
                "Rex Avulso", "PR-99", "Canina", "SRD", 14.5, "Macho",
                LocalDate.of(2022, 3, 10), "COMUM", "Dipirona", "Observação clínica");
        AbrirSolicitacaoGeralRequest reqEstruturado = new AbrirSolicitacaoGeralRequest(
                null,
                List.of(new ItemSolicitacaoCreateRequest(produtoComum.getId(), 1, null)),
                "Atendimento aula prática",
                null,
                null,
                "Aula Prática",
                null,
                dadosAvulso
        );
        mockMvc.perform(post("/api/v1/sfar/solicitacoes/geral")
                        .with(medicoJwt(MEDICO_A_USER_ID))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(reqEstruturado)))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.pacienteAvulsoDados.nome").value("Rex Avulso"))
                .andExpect(jsonPath("$.pacienteAvulsoDados.peso").value(14.5))
                .andExpect(jsonPath("$.pacienteAvulsoDados.alergias").value("Dipirona"))
                .andExpect(jsonPath("$.setor").value("Aula Prática"));

        mockMvc.perform(get("/api/v1/sfar/solicitacoes/setores").with(medicoJwt(MEDICO_A_USER_ID)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$", org.hamcrest.Matchers.hasItem("Aula Prática")));
    }

    @Test
    void fluxoFracionadoSolicitacao5MlDispensacaoEmFrasco10MlESegundaSolicitacaoConsomeRestante() throws Exception {
        Produto dipironaMl = new Produto();
        dipironaMl.setCodigo("MED-FRAC-SOL");
        dipironaMl.setNome("Dipirona Injetável Fracionável");
        dipironaMl.setCategoria("Medicamento");
        dipironaMl.setUnidadeMedida("FR");
        dipironaMl.setValorUnitario(14.00);
        dipironaMl.setFracionavel(true);
        dipironaMl.setConteudoPorUnidade(new BigDecimal("10"));
        dipironaMl.setUnidadeConteudo("mL");
        dipironaMl.setEstoqueMinimo(1);
        dipironaMl.setAtivo(true);
        dipironaMl = produtoRepository.save(dipironaMl);

        LocalDate hoje = LocalDate.now();
        var ent = estoqueService.registrarEntradaAvulsa(
                new RegistrarEntradaAvulsaRequest(
                        dipironaMl.getId(), "LOT-FRAC-SOL", "LabFrac", hoje.minusDays(2),
                        hoje.plusMonths(6), 2, new BigDecimal("14.00"), "A1", "Carga 2x10mL", null,
                        new BigDecimal("10"), "mL"),
                FARMA_USER_ID);
        long loteFracId = ent.loteId();

        // 1ª solicitação: médico solicita 5 mL
        AbrirSolicitacaoGeralRequest req1 = new AbrirSolicitacaoGeralRequest(
                animal.getId(),
                List.of(new ItemSolicitacaoCreateRequest(dipironaMl.getId(), new BigDecimal("5"), "Dose inicial", null, null)),
                "Analgesia", null, null);
        MvcResult r1 = mockMvc.perform(post("/api/v1/sfar/solicitacoes/geral")
                        .with(medicoJwt(MEDICO_A_USER_ID))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(req1)))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.itens[0].unidadeMedida").value("mL"))
                .andExpect(jsonPath("$.itens[0].fracionavel").value(true))
                .andReturn();
        JsonNode j1 = objectMapper.readTree(r1.getResponse().getContentAsString());
        long sol1Id = j1.get("id").asLong();
        long item1Id = j1.get("itens").get(0).get("id").asLong();

        mockMvc.perform(post("/api/v1/sfar/solicitacoes/{id}/iniciar-analise", sol1Id)
                        .with(farmaJwt()).contentType(MediaType.APPLICATION_JSON).content("{}"))
                .andExpect(status().isOk());
        mockMvc.perform(post("/api/v1/sfar/solicitacoes/{id}/dispensar", sol1Id)
                        .with(farmaJwt())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(new DispensarSolicitacaoRequest(
                                List.of(new DispensarItemRequest(item1Id, loteFracId, new BigDecimal("5"), null)),
                                "Dispensado 5 mL"))))
                .andExpect(status().isOk());

        Lote apos1 = loteRepository.findById(loteFracId).orElseThrow();
        assertThat(apos1.getQuantidadeAtual()).isEqualTo(1);
        assertThat(apos1.getConteudoAbertoAtual()).isEqualByComparingTo("5");
        assertThat(apos1.getSaldoTotalConteudo()).isEqualByComparingTo("15");

        // 2ª solicitação: médico solicita outros 5 mL -> consome o frasco aberto (sobra 1 fechado + 0 aberto = 10 mL)
        MvcResult r2 = mockMvc.perform(post("/api/v1/sfar/solicitacoes/geral")
                        .with(medicoJwt(MEDICO_A_USER_ID))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(req1)))
                .andExpect(status().isCreated())
                .andReturn();
        JsonNode j2 = objectMapper.readTree(r2.getResponse().getContentAsString());
        long sol2Id = j2.get("id").asLong();
        long item2Id = j2.get("itens").get(0).get("id").asLong();

        mockMvc.perform(post("/api/v1/sfar/solicitacoes/{id}/iniciar-analise", sol2Id)
                        .with(farmaJwt()).contentType(MediaType.APPLICATION_JSON).content("{}"))
                .andExpect(status().isOk());
        mockMvc.perform(post("/api/v1/sfar/solicitacoes/{id}/dispensar", sol2Id)
                        .with(farmaJwt())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(new DispensarSolicitacaoRequest(
                                List.of(new DispensarItemRequest(item2Id, loteFracId, new BigDecimal("5"), null)),
                                "Consumido restante do frasco aberto"))))
                .andExpect(status().isOk());

        Lote apos2 = loteRepository.findById(loteFracId).orElseThrow();
        assertThat(apos2.getQuantidadeAtual()).isEqualTo(1);
        assertThat(apos2.getConteudoAbertoAtual()).isEqualByComparingTo("0");
        assertThat(apos2.getSaldoTotalConteudo()).isEqualByComparingTo("10");
    }
}
