package br.edu.ufape.hvu.sfar.relatorio;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.jwt;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.patch;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;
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
import br.edu.ufape.hvu.sfar.estoque.domain.TipoBaixaEspecial;
import br.edu.ufape.hvu.sfar.estoque.dto.BaixaEspecialLoteRequest;
import br.edu.ufape.hvu.sfar.estoque.dto.RegistrarEntradaAvulsaRequest;
import br.edu.ufape.hvu.sfar.farmaceutico.domain.Farmaceutico;
import br.edu.ufape.hvu.sfar.farmaceutico.domain.FarmaceuticoRepository;
import br.edu.ufape.hvu.sfar.notificacao.domain.NotificacaoRepository;
import br.edu.ufape.hvu.sfar.produto.domain.Produto;
import br.edu.ufape.hvu.sfar.produto.domain.ProdutoRepository;
import br.edu.ufape.hvu.sfar.solicitacao.application.SolicitacaoService;
import br.edu.ufape.hvu.sfar.solicitacao.domain.ConferenciaDevolucaoItemRepository;
import br.edu.ufape.hvu.sfar.solicitacao.domain.DevolucaoItemMedicoRepository;
import br.edu.ufape.hvu.sfar.solicitacao.domain.DispensacaoItemRepository;
import br.edu.ufape.hvu.sfar.solicitacao.domain.HistoricoSolicitacaoRepository;
import br.edu.ufape.hvu.sfar.solicitacao.domain.ItemSolicitacaoRepository;
import br.edu.ufape.hvu.sfar.solicitacao.domain.ProtocoloContadorRepository;
import br.edu.ufape.hvu.sfar.solicitacao.domain.ReservaKitItemRepository;
import br.edu.ufape.hvu.sfar.solicitacao.domain.SolicitacaoRepository;
import br.edu.ufape.hvu.sfar.solicitacao.dto.AbrirSolicitacaoContingenciaRequest;
import br.edu.ufape.hvu.sfar.solicitacao.dto.AbrirSolicitacaoControladoRequest;
import br.edu.ufape.hvu.sfar.solicitacao.dto.DispensarItemRequest;
import br.edu.ufape.hvu.sfar.solicitacao.dto.DispensarSolicitacaoRequest;
import br.edu.ufape.hvu.sfar.solicitacao.dto.ItemSolicitacaoCreateRequest;

@ActiveProfiles("test")
@Testcontainers
@SpringBootTest
@AutoConfigureMockMvc
class NotificacaoERelatorioIntegrationTest {

    private static final String FARMA_USER_ID = "kc-farma-rel-it-001";
    private static final String MEDICO_USER_ID = "kc-medico-rel-it-001";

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

    @Autowired private MockMvc mockMvc;
    @Autowired private ObjectMapper objectMapper;
    @Autowired private EstoqueService estoqueService;
    @Autowired private SolicitacaoService solicitacaoService;
    @Autowired private NotificacaoRepository notificacaoRepository;
    @Autowired private FarmaceuticoRepository farmaceuticoRepository;
    @Autowired private MedicoRepository medicoRepository;
    @Autowired private AnimalRepository animalRepository;
    @Autowired private ProdutoRepository produtoRepository;
    @Autowired private LoteRepository loteRepository;
    @Autowired private NotaEntradaRepository notaEntradaRepository;
    @Autowired private MovimentacaoEstoqueRepository movimentacaoRepository;
    @Autowired private SolicitacaoRepository solicitacaoRepository;
    @Autowired private ItemSolicitacaoRepository itemRepository;
    @Autowired private DispensacaoItemRepository dispensacaoRepository;
    @Autowired private ReservaKitItemRepository reservaKitRepository;
    @Autowired private DevolucaoItemMedicoRepository devolucaoMedicoRepository;
    @Autowired private ConferenciaDevolucaoItemRepository conferenciaRepository;
    @Autowired private HistoricoSolicitacaoRepository historicoRepository;
    @Autowired private ProtocoloContadorRepository protocoloContadorRepository;

    private Produto produtoControlado;
    private Lote loteControlado;
    private Animal animal;

    @BeforeEach
    void preparar() {
        notificacaoRepository.deleteAll();
        conferenciaRepository.deleteAll();
        devolucaoMedicoRepository.deleteAll();
        reservaKitRepository.deleteAll();
        historicoRepository.deleteAll();
        dispensacaoRepository.deleteAll();
        itemRepository.deleteAll();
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
        farma.setNome("Dra. Fernanda Relatórios");
        farma.setEmail("fernanda.rel@hvu.edu.br");
        farma.setCpf("111.222.333-44");
        farma.setTelefone("(87) 99999-1001");
        farma.setCrf("CRF-PE 99100");
        farma.setUserId(FARMA_USER_ID);
        farmaceuticoRepository.save(farma);

        Medico medico = new Medico();
        medico.setNome("Dr. Lucas Clínico");
        medico.setEmail("lucas.rel@hvu.edu.br");
        medico.setCpf("222.333.444-55");
        medico.setTelefone("(87) 99999-2001");
        medico.setCrmv("CRMV-PE 3001");
        medico.setUserId(MEDICO_USER_ID);
        medico.setDeleted(false);
        medicoRepository.save(medico);

        animal = new Animal();
        animal.setNome("Rex");
        animal.setSexo("Macho");
        animal.setOrigemAnimal(OrigemAnimal.HVU);
        animal.setTipo(TipoAnimal.COMUM);
        animal.setCodigoProntuario("123");
        animal = animalRepository.save(animal);

        produtoControlado = new Produto();
        produtoControlado.setCodigo("CTR-REL-01");
        produtoControlado.setNome("Morfina 10mg/mL");
        produtoControlado.setCategoria("Medicamento Controlado");
        produtoControlado.setUnidadeMedida("AMP");
        produtoControlado.setValorUnitario(30.0);
        produtoControlado.setControleEspecial(true);
        produtoControlado.setExigeReceituario(true);
        produtoControlado.setEstoqueMinimo(8);
        produtoControlado.setAtivo(true);
        produtoControlado = produtoRepository.save(produtoControlado);

        LocalDate hoje = LocalDate.now();
        var ent = estoqueService.registrarEntradaAvulsa(
                new RegistrarEntradaAvulsaRequest(
                        produtoControlado.getId(), "LOT-MORF-01", "LabAnest", hoje.minusDays(5),
                        hoje.plusDays(25), 10, new BigDecimal("30.00"), "Cofre", "Entrada inicial", null),
                FARMA_USER_ID);
        loteControlado = loteRepository.findById(ent.loteId()).orElseThrow();
    }

    private RequestPostProcessor farmaJwt() {
        return jwt().jwt(j -> j.subject(FARMA_USER_ID))
                .authorities(new SimpleGrantedAuthority("ROLE_FARMACEUTICO"));
    }

    private RequestPostProcessor medicoJwt() {
        return jwt().jwt(j -> j.subject(MEDICO_USER_ID))
                .authorities(new SimpleGrantedAuthority("ROLE_MEDICO"));
    }

    private RequestPostProcessor roleJwt(String role) {
        return jwt().jwt(j -> j.subject("user-" + role.toLowerCase()))
                .authorities(new SimpleGrantedAuthority("ROLE_" + role));
    }

    @Test
    void fluxoCompletoNotificacoesAutomaticasRelatoriosGerenciaisELivroDeControlados() throws Exception {
        // 1. Alerta de lote vencendo em <= 60 dias (lote vence em 25 dias)
        int alertados = estoqueService.gerarAlertasLotesVencendo();
        assertThat(alertados).isEqualTo(1);
        // Reexecução deduplicada não duplica notificação não lida
        estoqueService.gerarAlertasLotesVencendo();
        mockMvc.perform(get("/api/v1/sfar/notificacoes/nao-lidas/contador").with(farmaJwt()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.naoLidas").value(1));

        // 2. Médico abre solicitação controlada -> notifica farmacêutico
        AbrirSolicitacaoControladoRequest reqCtrl = new AbrirSolicitacaoControladoRequest(
                animal.getId(),
                List.of(new ItemSolicitacaoCreateRequest(produtoControlado.getId(), 4, "Analgesia")),
                "Uso hospitalar", null, null, "Centro Cirúrgico");
        MvcResult ctrlRes = mockMvc.perform(post("/api/v1/sfar/solicitacoes/controlados")
                        .with(medicoJwt())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(reqCtrl)))
                .andExpect(status().isCreated())
                .andReturn();
        JsonNode ctrlJson = objectMapper.readTree(ctrlRes.getResponse().getContentAsString());
        long solId = ctrlJson.get("id").asLong();
        long itemId = ctrlJson.get("itens").get(0).get("id").asLong();

        // 3. Farmacêutico inicia análise e dispensa 4 unidades (saldo vai de 10 -> 6 <= estoqueMinimo 8):
        //    gera notificação ESTOQUE_BAIXO para farmacêutico e SOLICITACAO para médico!
        mockMvc.perform(post("/api/v1/sfar/solicitacoes/{id}/iniciar-analise", solId)
                        .with(farmaJwt())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{}"))
                .andExpect(status().isOk());

        DispensarSolicitacaoRequest dispReq = new DispensarSolicitacaoRequest(
                List.of(new DispensarItemRequest(itemId, loteControlado.getId(), 4, "REC-MORF-2026-01")),
                "Dispensado no cofre");
        mockMvc.perform(post("/api/v1/sfar/solicitacoes/{id}/dispensar", solId)
                        .with(farmaJwt())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(dispReq)))
                .andExpect(status().isOk());

        // Médico recebeu notificação de liberação e não pode marcar notificação do farmacêutico
        MvcResult medNotifs = mockMvc.perform(get("/api/v1/sfar/notificacoes").with(medicoJwt()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(1))
                .andExpect(jsonPath("$[0].lida").value(false))
                .andReturn();
        long notifMedicoId = objectMapper.readTree(medNotifs.getResponse().getContentAsString()).get(0).get("id").asLong();

        // Isolamento de posse: farmacêutico não pode marcar notificação do médico
        mockMvc.perform(patch("/api/v1/sfar/notificacoes/{id}/lida", notifMedicoId).with(farmaJwt()))
                .andExpect(status().isForbidden());

        // Médico marca como lida -> contador zera
        mockMvc.perform(patch("/api/v1/sfar/notificacoes/{id}/lida", notifMedicoId).with(medicoJwt()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.lida").value(true));
        mockMvc.perform(get("/api/v1/sfar/notificacoes/nao-lidas/contador").with(medicoJwt()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.naoLidas").value(0));

        // Farmacêutico recebeu 3 alertas (LOTE_VENCIMENTO + SOLICITACAO + ESTOQUE_BAIXO) e marca todas como lidas
        mockMvc.perform(get("/api/v1/sfar/notificacoes/nao-lidas/contador").with(farmaJwt()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.naoLidas").value(3));
        mockMvc.perform(patch("/api/v1/sfar/notificacoes/ler-todas").with(farmaJwt()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.naoLidas").value(0));

        // 4. Abre também 1 solicitação em contingência em outro setor para validar KPIs, série e filtro por setor
        AbrirSolicitacaoContingenciaRequest contReq = new AbrirSolicitacaoContingenciaRequest(
                animal.getId(), null, "Urgência assistencial", "Choque", null,
                List.of(new ItemSolicitacaoCreateRequest(produtoControlado.getId(), 1, null)),
                "Emergência");
        mockMvc.perform(post("/api/v1/sfar/solicitacoes/contingencia")
                        .with(medicoJwt())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(contReq)))
                .andExpect(status().isCreated());

        // 5. Relatório de Solicitações & Contingência (KPIs + série semanal + top itens)
        LocalDate hoje = LocalDate.now();
        mockMvc.perform(get("/api/v1/sfar/relatorios/solicitacoes")
                        .param("dataInicio", hoje.minusDays(7).toString())
                        .param("dataFim", hoje.toString())
                        .with(farmaJwt()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.totalSolicitacoes").value(2))
                .andExpect(jsonPath("$.contingenciasARegularizar48h").value(1))
                .andExpect(jsonPath("$.serieSemanal.length()").value(1))
                .andExpect(jsonPath("$.topItensSolicitados[0].totalSolicitado").value(5))
                .andExpect(jsonPath("$.topItensSolicitados[0].totalDispensado").value(4));

        // Filtro por setor nos relatórios e na fila de solicitações
        mockMvc.perform(get("/api/v1/sfar/relatorios/solicitacoes")
                        .param("setor", "Centro Cirúrgico")
                        .with(farmaJwt()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.totalSolicitacoes").value(1))
                .andExpect(jsonPath("$.solicitacoes[0].setor").value("Centro Cirúrgico"));

        mockMvc.perform(get("/api/v1/sfar/solicitacoes")
                        .param("setor", "Emergência")
                        .with(farmaJwt()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(1))
                .andExpect(jsonPath("$[0].setor").value("Emergência"));

        // 6. Relatório de Movimentações
        mockMvc.perform(get("/api/v1/sfar/relatorios/movimentacoes").with(farmaJwt()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(2));

        // 7. Descarte direto (baixa especial) de controlado + Livro / Extrato Auditável (SFAR-90)
        estoqueService.registrarBaixaEspecial(
                loteControlado.getId(),
                new BaixaEspecialLoteRequest(TipoBaixaEspecial.DESCARTE, 1, "Ampola trincada no cofre", null),
                FARMA_USER_ID);

        mockMvc.perform(get("/api/v1/sfar/relatorios/controlados").with(farmaJwt()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.totalRegistros").value(3))
                .andExpect(jsonPath("$.totalEntradas").value(10))
                .andExpect(jsonPath("$.totalDispensacoes").value(4))
                .andExpect(jsonPath("$.totalDescartesOuPerdas").value(1))
                .andExpect(jsonPath("$.registros[?(@.numeroReceituario == 'REC-MORF-2026-01')]").isNotEmpty());

        // 8. Rotina agendada de contingência vencida gera notificação deduplicada para médico e farmacêutico
        var contingencia = solicitacaoRepository.findAll().stream()
                .filter(s -> s.isContingencia()).findFirst().orElseThrow();
        contingencia.setPrazoRegularizacaoContingencia(LocalDateTime.now().minusHours(2));
        solicitacaoRepository.save(contingencia);
        assertThat(solicitacaoService.processarAlertasContingenciasVencidas()).isEqualTo(1);
        solicitacaoService.processarAlertasContingenciasVencidas();
        mockMvc.perform(get("/api/v1/sfar/notificacoes/nao-lidas/contador").with(medicoJwt()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.naoLidas").value(1));
    }

    @ParameterizedTest
    @ValueSource(strings = { "MEDICO", "SECRETARIO", "TUTOR", "PATOLOGISTA", "ADMIN_LAPA" })
    void somenteFarmaceuticoPodeAcessarRelatoriosGerenciais(String role) throws Exception {
        mockMvc.perform(get("/api/v1/sfar/relatorios/solicitacoes").with(roleJwt(role)))
                .andExpect(status().isForbidden());
        mockMvc.perform(get("/api/v1/sfar/relatorios/movimentacoes").with(roleJwt(role)))
                .andExpect(status().isForbidden());
        mockMvc.perform(get("/api/v1/sfar/relatorios/devolucoes").with(roleJwt(role)))
                .andExpect(status().isForbidden());
        mockMvc.perform(get("/api/v1/sfar/relatorios/controlados").with(roleJwt(role)))
                .andExpect(status().isForbidden());
    }

    @ParameterizedTest
    @ValueSource(strings = { "SECRETARIO", "TUTOR", "PATOLOGISTA", "ADMIN_LAPA" })
    void perfisForaDaSfarRecebem403EmNotificacoes(String role) throws Exception {
        mockMvc.perform(get("/api/v1/sfar/notificacoes").with(roleJwt(role)))
                .andExpect(status().isForbidden());
        mockMvc.perform(get("/api/v1/sfar/notificacoes/nao-lidas/contador").with(roleJwt(role)))
                .andExpect(status().isForbidden());
    }
}
