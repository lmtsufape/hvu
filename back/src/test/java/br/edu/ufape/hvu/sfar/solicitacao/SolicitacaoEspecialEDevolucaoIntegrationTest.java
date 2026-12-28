package br.edu.ufape.hvu.sfar.solicitacao;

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
import br.edu.ufape.hvu.sfar.estoque.domain.SituacaoLote;
import br.edu.ufape.hvu.sfar.estoque.domain.MovimentacaoEstoqueRepository;
import br.edu.ufape.hvu.sfar.estoque.domain.NotaEntradaRepository;
import br.edu.ufape.hvu.sfar.estoque.domain.TipoMovimentacao;
import br.edu.ufape.hvu.sfar.estoque.dto.RegistrarEntradaAvulsaRequest;
import br.edu.ufape.hvu.sfar.farmaceutico.domain.Farmaceutico;
import br.edu.ufape.hvu.sfar.farmaceutico.domain.FarmaceuticoRepository;
import br.edu.ufape.hvu.sfar.produto.domain.Produto;
import br.edu.ufape.hvu.sfar.produto.domain.ProdutoRepository;
import br.edu.ufape.hvu.sfar.solicitacao.domain.CategoriaSolicitacao;
import br.edu.ufape.hvu.sfar.solicitacao.domain.ConferenciaDevolucaoItemRepository;
import br.edu.ufape.hvu.sfar.solicitacao.domain.DestinacaoItem;
import br.edu.ufape.hvu.sfar.solicitacao.domain.DevolucaoItemMedicoRepository;
import br.edu.ufape.hvu.sfar.solicitacao.domain.DispensacaoItemRepository;
import br.edu.ufape.hvu.sfar.solicitacao.domain.HistoricoSolicitacaoRepository;
import br.edu.ufape.hvu.sfar.solicitacao.domain.ItemSolicitacaoRepository;
import br.edu.ufape.hvu.sfar.solicitacao.domain.ModeloKitRepository;
import br.edu.ufape.hvu.sfar.solicitacao.domain.ProtocoloContadorRepository;
import br.edu.ufape.hvu.sfar.solicitacao.domain.ReservaKitItemRepository;
import br.edu.ufape.hvu.sfar.solicitacao.domain.Solicitacao;
import br.edu.ufape.hvu.sfar.solicitacao.domain.SolicitacaoRepository;
import br.edu.ufape.hvu.sfar.solicitacao.dto.AbrirKitCirurgicoRequest;
import br.edu.ufape.hvu.sfar.solicitacao.dto.AbrirSolicitacaoContingenciaRequest;
import br.edu.ufape.hvu.sfar.solicitacao.dto.AbrirSolicitacaoControladoRequest;
import br.edu.ufape.hvu.sfar.solicitacao.dto.ConferirDevolucaoRequest;
import br.edu.ufape.hvu.sfar.solicitacao.dto.ConfirmarEntregaRequest;
import br.edu.ufape.hvu.sfar.solicitacao.dto.DispensarItemRequest;
import br.edu.ufape.hvu.sfar.solicitacao.dto.DispensarSolicitacaoRequest;
import br.edu.ufape.hvu.sfar.solicitacao.dto.ItemSolicitacaoCreateRequest;
import br.edu.ufape.hvu.sfar.solicitacao.dto.ProrrogarDevolucaoKitRequest;
import br.edu.ufape.hvu.sfar.solicitacao.dto.RegistrarDevolucaoMedicoRequest;
import br.edu.ufape.hvu.sfar.solicitacao.dto.RegularizarContingenciaRequest;
import br.edu.ufape.hvu.sfar.solicitacao.dto.ReservarKitRequest;
import br.edu.ufape.hvu.sfar.solicitacao.dto.SalvarModeloKitRequest;

@ActiveProfiles("test")
@Testcontainers
@SpringBootTest
@AutoConfigureMockMvc
class SolicitacaoEspecialEDevolucaoIntegrationTest {

    private static final String FARMA_USER_ID = "kc-farma-esp-it-001";
    private static final String MEDICO_USER_ID = "kc-medico-esp-it-001";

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
    @Autowired private FarmaceuticoRepository farmaceuticoRepository;
    @Autowired private MedicoRepository medicoRepository;
    @Autowired private AnimalRepository animalRepository;
    @Autowired private ProdutoRepository produtoRepository;
    @Autowired private LoteRepository loteRepository;
    @Autowired private NotaEntradaRepository notaEntradaRepository;
    @Autowired private MovimentacaoEstoqueRepository movimentacaoRepository;
    @Autowired private SolicitacaoRepository solicitacaoRepository;
    @Autowired private ItemSolicitacaoRepository itemSolicitacaoRepository;
    @Autowired private DispensacaoItemRepository dispensacaoItemRepository;
    @Autowired private ReservaKitItemRepository reservaKitRepository;
    @Autowired private DevolucaoItemMedicoRepository devolucaoMedicoRepository;
    @Autowired private ConferenciaDevolucaoItemRepository conferenciaRepository;
    @Autowired private HistoricoSolicitacaoRepository historicoRepository;
    @Autowired private ProtocoloContadorRepository protocoloContadorRepository;
    @Autowired private ModeloKitRepository modeloKitRepository;

    private Produto produtoComum;
    private Produto produtoControlado;
    private Lote loteComum;
    private Lote loteControlado;
    private Animal animal;
    private Medico medico;

    @BeforeEach
    void preparar() {
        conferenciaRepository.deleteAll();
        devolucaoMedicoRepository.deleteAll();
        reservaKitRepository.deleteAll();
        historicoRepository.deleteAll();
        dispensacaoItemRepository.deleteAll();
        itemSolicitacaoRepository.deleteAll();
        solicitacaoRepository.deleteAll();
        modeloKitRepository.deleteAll();
        protocoloContadorRepository.deleteAll();
        movimentacaoRepository.deleteAll();
        loteRepository.deleteAll();
        notaEntradaRepository.deleteAll();
        produtoRepository.deleteAll();
        animalRepository.deleteAll();
        medicoRepository.deleteAll();
        farmaceuticoRepository.deleteAll();

        Farmaceutico farma = new Farmaceutico();
        farma.setNome("Dra. Fernanda SFAR");
        farma.setEmail("fernanda.esp@hvu.edu.br");
        farma.setCpf("111.222.333-44");
        farma.setTelefone("(87) 99999-1001");
        farma.setCrf("CRF-PE 88100");
        farma.setUserId(FARMA_USER_ID);
        farmaceuticoRepository.save(farma);

        medico = new Medico();
        medico.setNome("Dr. Henrique Cirurgião");
        medico.setEmail("henrique.esp@hvu.edu.br");
        medico.setCpf("222.333.444-55");
        medico.setTelefone("(87) 99999-2001");
        medico.setCrmv("CRMV-PE 2001");
        medico.setUserId(MEDICO_USER_ID);
        medico.setDeleted(false);
        medico = medicoRepository.save(medico);

        animal = new Animal();
        animal.setNome("Luna");
        animal.setSexo("Fêmea");
        animal.setOrigemAnimal(OrigemAnimal.HVU);
        animal.setTipo(TipoAnimal.COMUM);
        animal.setCodigoProntuario("099");
        animal = animalRepository.save(animal);

        produtoComum = new Produto();
        produtoComum.setCodigo("MAT-ESP-01");
        produtoComum.setNome("Fio de Sutura Nylon 3-0");
        produtoComum.setCategoria("Material Cirúrgico");
        produtoComum.setUnidadeMedida("UN");
        produtoComum.setValorUnitario(8.0);
        produtoComum.setControleEspecial(false);
        produtoComum.setExigeReceituario(false);
        produtoComum.setEstoqueMinimo(5);
        produtoComum.setAtivo(true);
        produtoComum = produtoRepository.save(produtoComum);

        produtoControlado = new Produto();
        produtoControlado.setCodigo("CTR-ESP-01");
        produtoControlado.setNome("Cloridrato de Cetamina 10%");
        produtoControlado.setCategoria("Medicamento Controlado");
        produtoControlado.setUnidadeMedida("FR");
        produtoControlado.setValorUnitario(45.0);
        produtoControlado.setControleEspecial(true);
        produtoControlado.setExigeReceituario(true);
        produtoControlado.setEstoqueMinimo(2);
        produtoControlado.setAtivo(true);
        produtoControlado = produtoRepository.save(produtoControlado);

        LocalDate hoje = LocalDate.now();
        var ent1 = estoqueService.registrarEntradaAvulsa(
                new RegistrarEntradaAvulsaRequest(
                        produtoComum.getId(), "LOT-FIO-01", "LabCir", hoje.minusDays(5),
                        hoje.plusMonths(10), 20, new BigDecimal("8.00"), "A2", "Saldo inicial", null),
                FARMA_USER_ID);
        loteComum = loteRepository.findById(ent1.loteId()).orElseThrow();

        var ent2 = estoqueService.registrarEntradaAvulsa(
                new RegistrarEntradaAvulsaRequest(
                        produtoControlado.getId(), "LOT-CET-01", "LabAnest", hoje.minusDays(5),
                        hoje.plusMonths(10), 10, new BigDecimal("45.00"), "Cofre", "Saldo controlado", null),
                FARMA_USER_ID);
        loteControlado = loteRepository.findById(ent2.loteId()).orElseThrow();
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
    void fluxoControladosEContingenciaComSuspensaoERegularizacao() throws Exception {
        // 1. Controlados rejeita produto comum
        AbrirSolicitacaoControladoRequest invalido = new AbrirSolicitacaoControladoRequest(
                animal.getId(),
                List.of(new ItemSolicitacaoCreateRequest(produtoComum.getId(), 2, null)),
                null, null, null);
        mockMvc.perform(post("/api/v1/sfar/solicitacoes/controlados")
                        .with(medicoJwt())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(invalido)))
                .andExpect(status().isBadRequest());

        // 2. Controlados aceita produto controlado
        AbrirSolicitacaoControladoRequest valido = new AbrirSolicitacaoControladoRequest(
                animal.getId(),
                List.of(new ItemSolicitacaoCreateRequest(produtoControlado.getId(), 1, "Sedação")),
                "Anestesia", null, null);
        mockMvc.perform(post("/api/v1/sfar/solicitacoes/controlados")
                        .with(medicoJwt())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(valido)))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.categoria").value("MEDICAMENTOS_CONTROLADOS"));

        // 3. Contingência retroativa aberta pelo médico já nasce CONCLUIDA aguardando comprovação da farmácia
        AbrirSolicitacaoContingenciaRequest contReq = new AbrirSolicitacaoContingenciaRequest(
                animal.getId(),
                null,
                "Urgência assistencial",
                "Paciente chegou em choque hipovolêmico.",
                "Atendimento imediato",
                List.of(new ItemSolicitacaoCreateRequest(produtoComum.getId(), 3, null)));
        MvcResult contRes = mockMvc.perform(post("/api/v1/sfar/solicitacoes/contingencia")
                        .with(medicoJwt())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(contReq)))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.status").value("CONCLUIDA"))
                .andExpect(jsonPath("$.contingencia").value(true))
                .andExpect(jsonPath("$.dataHoraOcorrencia").isNotEmpty())
                .andExpect(jsonPath("$.prazoRegularizacaoContingencia").isNotEmpty())
                .andExpect(jsonPath("$.contingenciaRegularizada").value(false))
                .andReturn();
        JsonNode contJson = objectMapper.readTree(contRes.getResponse().getContentAsString());
        long contId = contJson.get("id").asLong();
        long contItemId = contJson.get("itens").get(0).get("id").asLong();

        // 4. Contingência NUNCA suspende o médico — mesmo com prazo retroagido, médico continua podendo abrir nova contingência
        Solicitacao contEntity = solicitacaoRepository.findById(contId).orElseThrow();
        contEntity.setPrazoRegularizacaoContingencia(LocalDateTime.now().minusHours(2));
        solicitacaoRepository.save(contEntity);

        mockMvc.perform(get("/api/v1/sfar/solicitacoes/minhas/restricoes").with(medicoJwt()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.suspensoContingencia").value(false));

        mockMvc.perform(post("/api/v1/sfar/solicitacoes/contingencia")
                        .with(medicoJwt())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(contReq)))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.status").value("CONCLUIDA"))
                .andExpect(jsonPath("$.contingenciaRegularizada").value(false));

        // 5. Médico não pode comprovar sua própria contingência (403); somente farmacêutico comprova (com baixa de lote)
        mockMvc.perform(post("/api/v1/sfar/solicitacoes/{id}/regularizar-contingencia", contId)
                        .with(medicoJwt())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(
                                new RegularizarContingenciaRequest("Tentativa do médico"))))
                .andExpect(status().isForbidden());

        mockMvc.perform(post("/api/v1/sfar/solicitacoes/{id}/regularizar-contingencia", contId)
                        .with(farmaJwt())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(
                                new RegularizarContingenciaRequest(
                                        "Comprovado com receita física e baixa de lote.",
                                        List.of(new DispensarItemRequest(contItemId, loteComum.getId(), 3, null))))))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("CONCLUIDA"))
                .andExpect(jsonPath("$.contingenciaRegularizada").value(true));
        assertThat(loteRepository.findById(loteComum.getId()).orElseThrow().getQuantidadeAtual()).isEqualTo(17);

        mockMvc.perform(get("/api/v1/sfar/solicitacoes/minhas/restricoes").with(medicoJwt()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.suspensoContingencia").value(false));

        mockMvc.perform(post("/api/v1/sfar/solicitacoes/contingencia")
                        .with(medicoJwt())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(contReq)))
                .andExpect(status().isCreated());
    }

    @Test
    void fluxoCompletoKitCirurgicoReservaSemBaixaDuplicadaDevolucaoConferenciaReintegracaoESuspensao()
            throws Exception {
        // 1. Farmacêutico cria Modelo de Kit Padronizado e médico consulta
        SalvarModeloKitRequest modeloReq = new SalvarModeloKitRequest(
                "Kit Ovariohisterectomia",
                "Kit básico padrão",
                true,
                List.of(
                        new SalvarModeloKitRequest.ItemModeloKitRequest(produtoComum.getId(), 4, "Fios"),
                        new SalvarModeloKitRequest.ItemModeloKitRequest(produtoControlado.getId(), 2, "Anestésico")
                ));
        MvcResult modeloCriadoRes = mockMvc.perform(post("/api/v1/sfar/modelos-kit")
                        .with(farmaJwt())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(modeloReq)))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.itens.length()").value(2))
                .andReturn();
        long modeloId = objectMapper.readTree(modeloCriadoRes.getResponse().getContentAsString()).get("id").asLong();

        // Editar modelo mantendo produto existente não deve violar uq_sfar_modelo_kit_produto
        SalvarModeloKitRequest modeloAtualizadoReq = new SalvarModeloKitRequest(
                "Kit Ovariohisterectomia",
                "Kit básico atualizado",
                true,
                List.of(
                        new SalvarModeloKitRequest.ItemModeloKitRequest(produtoComum.getId(), 5, "Fios reforçados"),
                        new SalvarModeloKitRequest.ItemModeloKitRequest(produtoControlado.getId(), 2, "Anestésico")
                ));
        mockMvc.perform(patch("/api/v1/sfar/modelos-kit/{id}", modeloId)
                        .with(farmaJwt())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(modeloAtualizadoReq)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.itens[0].quantidadePadrao").value(5));

        // Médico não pode consultar modelo inativo mesmo com apenasAtivos=false
        mockMvc.perform(patch("/api/v1/sfar/modelos-kit/{id}/ativo", modeloId)
                        .param("ativo", "false")
                        .with(farmaJwt()))
                .andExpect(status().isOk());
        mockMvc.perform(get("/api/v1/sfar/modelos-kit")
                        .param("apenasAtivos", "false")
                        .with(medicoJwt()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(0));
        mockMvc.perform(get("/api/v1/sfar/modelos-kit/{id}", modeloId).with(medicoJwt()))
                .andExpect(status().isForbidden());
        mockMvc.perform(patch("/api/v1/sfar/modelos-kit/{id}/ativo", modeloId)
                        .param("ativo", "true")
                        .with(farmaJwt()))
                .andExpect(status().isOk());

        mockMvc.perform(get("/api/v1/sfar/modelos-kit").with(medicoJwt()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(1));

        // 2. Kit com < 24h sem justificativa é rejeitado (400)
        AbrirKitCirurgicoRequest semJust = new AbrirKitCirurgicoRequest(
                animal.getId(),
                LocalDateTime.now().plusHours(4),
                false,
                null,
                "Cirurgia",
                List.of(new ItemSolicitacaoCreateRequest(produtoComum.getId(), 4, null)));
        mockMvc.perform(post("/api/v1/sfar/solicitacoes/kit-cirurgico")
                        .with(medicoJwt())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(semJust)))
                .andExpect(status().isBadRequest());

        // 3. Kit com urgência justificada (< 24h) é aceito
        AbrirKitCirurgicoRequest kitUrgente = new AbrirKitCirurgicoRequest(
                animal.getId(),
                LocalDateTime.now().plusHours(6),
                true,
                "Torção gástrica de emergência",
                "Centro cirúrgico 1",
                List.of(
                        new ItemSolicitacaoCreateRequest(produtoComum.getId(), 4, null),
                        new ItemSolicitacaoCreateRequest(produtoControlado.getId(), 2, null)
                ));
        MvcResult kitRes = mockMvc.perform(post("/api/v1/sfar/solicitacoes/kit-cirurgico")
                        .with(medicoJwt())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(kitUrgente)))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.categoria").value("KIT_CIRURGICO"))
                .andExpect(jsonPath("$.urgenciaKit").value(true))
                .andExpect(jsonPath("$.prazoMontagem").isNotEmpty())
                .andReturn();

        JsonNode kitJson = objectMapper.readTree(kitRes.getResponse().getContentAsString());
        long kitId = kitJson.get("id").asLong();
        long itemComumId = kitJson.get("itens").get(0).get("id").asLong();
        long itemCtrlId = kitJson.get("itens").get(1).get("id").asLong();

        // 4. Farmacêutico inicia análise, autoriza urgência e reserva estoque (20 -> 16 e 10 -> 8)
        mockMvc.perform(post("/api/v1/sfar/solicitacoes/{id}/autorizar-urgencia-kit", kitId)
                        .with(farmaJwt())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{}"))
                .andExpect(status().isBadRequest());

        mockMvc.perform(post("/api/v1/sfar/solicitacoes/{id}/iniciar-analise", kitId)
                        .with(farmaJwt())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("EM_ANALISE"));

        mockMvc.perform(post("/api/v1/sfar/solicitacoes/{id}/autorizar-urgencia-kit", kitId)
                        .with(farmaJwt())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.urgenciaKitAutorizada").value(true));

        ReservarKitRequest resReq = new ReservarKitRequest(List.of(
                new ReservarKitRequest.ItemReservaRequest(itemComumId, loteComum.getId(), 4),
                new ReservarKitRequest.ItemReservaRequest(itemCtrlId, loteControlado.getId(), 2)
        ));
        mockMvc.perform(post("/api/v1/sfar/solicitacoes/{id}/reservar-kit", kitId)
                        .with(farmaJwt())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(resReq)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.itens[0].quantidadeReservadaAtiva").value(4));

        assertThat(loteRepository.findById(loteComum.getId()).orElseThrow().getQuantidadeAtual()).isEqualTo(16);
        assertThat(loteRepository.findById(loteControlado.getId()).orElseThrow().getQuantidadeAtual()).isEqualTo(8);

        // 5. Dispensação consome a reserva SEM debitar novamente (saldos permanecem 16 e 8!)
        DispensarSolicitacaoRequest dispReq = new DispensarSolicitacaoRequest(
                List.of(
                        new DispensarItemRequest(itemComumId, loteComum.getId(), 4, null),
                        new DispensarItemRequest(itemCtrlId, loteControlado.getId(), 2, "REC-KIT-001")
                ),
                "Kit montado e lacrado");
        mockMvc.perform(post("/api/v1/sfar/solicitacoes/{id}/dispensar", kitId)
                        .with(farmaJwt())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(dispReq)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("DISPONIVEL_PARA_RETIRADA"));

        assertThat(loteRepository.findById(loteComum.getId()).orElseThrow().getQuantidadeAtual()).isEqualTo(16);
        assertThat(loteRepository.findById(loteControlado.getId()).orElseThrow().getQuantidadeAtual()).isEqualTo(8);

        // 6. Entrega pela farmácia já coloca o Kit em AGUARDANDO_DEVOLUCAO_KIT com dataLimiteDevolucaoKit;
        // recebimento posterior pelo médico apenas registra aceite mantendo o status
        mockMvc.perform(post("/api/v1/sfar/solicitacoes/{id}/confirmar-entrega", kitId)
                        .with(farmaJwt())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(new ConfirmarEntregaRequest("Entregue"))))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("AGUARDANDO_DEVOLUCAO_KIT"))
                .andExpect(jsonPath("$.dataLimiteDevolucaoKit").isNotEmpty());
        mockMvc.perform(post("/api/v1/sfar/solicitacoes/{id}/confirmar-recebimento", kitId)
                        .with(medicoJwt())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(new ConfirmarEntregaRequest("Recebido"))))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("AGUARDANDO_DEVOLUCAO_KIT"))
                .andExpect(jsonPath("$.confirmadoRecebimentoEm").isNotEmpty())
                .andExpect(jsonPath("$.dataLimiteDevolucaoKit").isNotEmpty());

        // 7. Atraso na devolução do kit suspende abertura de novos kits
        Solicitacao kitEntity = solicitacaoRepository.findById(kitId).orElseThrow();
        kitEntity.setDataLimiteDevolucaoKit(LocalDateTime.now().minusHours(5));
        solicitacaoRepository.save(kitEntity);

        mockMvc.perform(get("/api/v1/sfar/solicitacoes/minhas/restricoes").with(medicoJwt()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.suspensoKitCirurgico").value(true));

        AbrirKitCirurgicoRequest novoKit = new AbrirKitCirurgicoRequest(
                animal.getId(), LocalDateTime.now().plusDays(2), false, null, null,
                List.of(new ItemSolicitacaoCreateRequest(produtoComum.getId(), 1, null)));
        mockMvc.perform(post("/api/v1/sfar/solicitacoes/kit-cirurgico")
                        .with(medicoJwt())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(novoKit)))
                .andExpect(status().isBadRequest());

        // Farmacêutico pode conceder prazo excepcional (+3 dias úteis)
        mockMvc.perform(post("/api/v1/sfar/solicitacoes/{id}/prorrogar-devolucao-kit", kitId)
                        .with(farmaJwt())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(
                                new ProrrogarDevolucaoKitRequest("Cirurgia prolongada em internação"))))
                .andExpect(status().isOk());

        // 8. Médico consulta devolvíveis e registra devolução -> CONFERENCIA_KIT
        mockMvc.perform(get("/api/v1/sfar/solicitacoes/minhas/devolviveis").with(medicoJwt()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(1));

        RegistrarDevolucaoMedicoRequest devReq = new RegistrarDevolucaoMedicoRequest(
                "SOBRA_KIT_CIRURGICO",
                "Encerramento da cirurgia com sobras",
                "2 fios lacrados devolvidos",
                List.of(new RegistrarDevolucaoMedicoRequest.ItemDevolucaoMedicoRequest(
                        itemComumId, loteComum.getId(), 2, "Embalagem íntegra")));
        mockMvc.perform(post("/api/v1/sfar/solicitacoes/{id}/registrar-devolucao", kitId)
                        .with(medicoJwt())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(devReq)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("CONFERENCIA_KIT"))
                .andExpect(jsonPath("$.devolucoesInformadas.length()").value(1));

        // 9. Conferência rejeita BAIXA_USO de controlado sem receituário (400)
        ConferirDevolucaoRequest semRec = new ConferirDevolucaoRequest(
                "Conferência",
                List.of(new ConferirDevolucaoRequest.ItemConferenciaRequest(
                        itemCtrlId, loteControlado.getId(), DestinacaoItem.BAIXA_USO, 2, null, null, null)));
        mockMvc.perform(post("/api/v1/sfar/solicitacoes/{id}/conferir-devolucao", kitId)
                        .with(farmaJwt())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(semRec)))
                .andExpect(status().isBadRequest());

        // 9.1. Conferência parcial de kit cirúrgico (omitindo item controlado) é rejeitada (400)
        ConferirDevolucaoRequest parcialIncompleta = new ConferirDevolucaoRequest(
                "Conferência incompleta",
                List.of(new ConferirDevolucaoRequest.ItemConferenciaRequest(
                        itemComumId, loteComum.getId(), DestinacaoItem.BAIXA_USO, 4, null, null, null)));
        mockMvc.perform(post("/api/v1/sfar/solicitacoes/{id}/conferir-devolucao", kitId)
                        .with(farmaJwt())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(parcialIncompleta)))
                .andExpect(status().isBadRequest());

        // 10. Conferência completa: 2 RETORNO_ESTOQUE (+2 no loteComum: 16->18), 1 DESCARTE_AVARIA, 1 BAIXA_USO; 2 BAIXA_USO controlado com receituário
        ConferirDevolucaoRequest confOk = new ConferirDevolucaoRequest(
                "Conferência concluída",
                List.of(
                        new ConferirDevolucaoRequest.ItemConferenciaRequest(
                                itemComumId, loteComum.getId(), DestinacaoItem.RETORNO_ESTOQUE, 2, null, null, "Reintegrado"),
                        new ConferirDevolucaoRequest.ItemConferenciaRequest(
                                itemComumId, loteComum.getId(), DestinacaoItem.DESCARTE_AVARIA, 1, null, "Embalagem rasgada", null),
                        new ConferirDevolucaoRequest.ItemConferenciaRequest(
                                itemComumId, loteComum.getId(), DestinacaoItem.BAIXA_USO, 1, null, null, null),
                        new ConferirDevolucaoRequest.ItemConferenciaRequest(
                                itemCtrlId, loteControlado.getId(), DestinacaoItem.BAIXA_USO, 2, "REC-KIT-USO-001", null, null)
                ));
        mockMvc.perform(post("/api/v1/sfar/solicitacoes/{id}/conferir-devolucao", kitId)
                        .with(farmaJwt())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(confOk)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("CONCLUIDA"))
                .andExpect(jsonPath("$.conferenciasDevolucao.length()").value(4));

        // Saldo do loteComum voltou de 16 para 18; descarte registrou SAIDA_DESCARTE sem debitar novamente!
        assertThat(loteRepository.findById(loteComum.getId()).orElseThrow().getQuantidadeAtual()).isEqualTo(18);
        assertThat(movimentacaoRepository.findAll().stream()
                .anyMatch(m -> m.getTipoMovimentacao() == TipoMovimentacao.ENTRADA_DEVOLUCAO)).isTrue();
        assertThat(movimentacaoRepository.findAll().stream()
                .anyMatch(m -> m.getTipoMovimentacao() == TipoMovimentacao.SAIDA_DESCARTE)).isTrue();

        // Segunda devolução do mesmo kit já concluído deve ser rejeitada (evita inflação de estoque)
        mockMvc.perform(post("/api/v1/sfar/solicitacoes/{id}/registrar-devolucao", kitId)
                        .with(medicoJwt())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(devReq)))
                .andExpect(status().isBadRequest());
        assertThat(loteRepository.findById(loteComum.getId()).orElseThrow().getQuantidadeAtual()).isEqualTo(18);

        // Contingência rejeita categoria KIT_CIRURGICO (deve usar fluxo de kit urgente)
        AbrirSolicitacaoContingenciaRequest contKitInvalida = new AbrirSolicitacaoContingenciaRequest(
                animal.getId(), CategoriaSolicitacao.KIT_CIRURGICO,
                "Urgência assistencial", "Tentativa de bypass", null,
                List.of(new ItemSolicitacaoCreateRequest(produtoComum.getId(), 1, null)));
        mockMvc.perform(post("/api/v1/sfar/solicitacoes/contingencia")
                        .with(medicoJwt())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(contKitInvalida)))
                .andExpect(status().isBadRequest());

        // Suspensão de kit foi levantada -> novo kit permitido!
        mockMvc.perform(post("/api/v1/sfar/solicitacoes/kit-cirurgico")
                        .with(medicoJwt())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(novoKit)))
                .andExpect(status().isCreated());
    }

    @ParameterizedTest
    @ValueSource(strings = { "SECRETARIO", "TUTOR", "PATOLOGISTA", "ADMIN_LAPA" })
    void perfisSemAcessoSfarDevemReceber403EmTodosOsNovosEndpoints(String role) throws Exception {
        mockMvc.perform(get("/api/v1/sfar/solicitacoes/minhas/restricoes").with(roleJwt(role)))
                .andExpect(status().isForbidden());
        mockMvc.perform(get("/api/v1/sfar/solicitacoes/minhas/devolviveis").with(roleJwt(role)))
                .andExpect(status().isForbidden());
        mockMvc.perform(get("/api/v1/sfar/modelos-kit").with(roleJwt(role)))
                .andExpect(status().isForbidden());
        SalvarModeloKitRequest modeloValido = new SalvarModeloKitRequest(
                "Modelo 403", null, true,
                List.of(new SalvarModeloKitRequest.ItemModeloKitRequest(produtoComum.getId(), 1, null)));
        mockMvc.perform(post("/api/v1/sfar/modelos-kit")
                        .with(roleJwt(role))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(modeloValido)))
                .andExpect(status().isForbidden());
        AbrirSolicitacaoContingenciaRequest cont403 = new AbrirSolicitacaoContingenciaRequest(
                animal.getId(), null, "Urgência assistencial", "Teste 403", null,
                List.of(new ItemSolicitacaoCreateRequest(produtoComum.getId(), 1, null)),
                "Emergência", medico.getId());
        mockMvc.perform(post("/api/v1/sfar/solicitacoes/contingencia")
                        .with(roleJwt(role))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(cont403)))
                .andExpect(status().isForbidden());
        mockMvc.perform(get("/api/v1/sfar/solicitacoes/medicos/{id}/restricoes", medico.getId())
                        .with(roleJwt(role)))
                .andExpect(status().isForbidden());
    }

    @Test
    void farmaceuticoPodeAbrirContingenciaVinculandoMedicoResponsavel() throws Exception {
        // Sem medicoId -> 400 Bad Request
        AbrirSolicitacaoContingenciaRequest semMedico = new AbrirSolicitacaoContingenciaRequest(
                animal.getId(), null, "Urgência assistencial", "Formulário físico emergencial", null,
                List.of(new ItemSolicitacaoCreateRequest(produtoComum.getId(), 2, null)),
                "Emergência", null);
        mockMvc.perform(post("/api/v1/sfar/solicitacoes/contingencia")
                        .with(farmaJwt())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(semMedico)))
                .andExpect(status().isBadRequest());

        // Consulta de restrições do médico pelo farmacêutico
        mockMvc.perform(get("/api/v1/sfar/solicitacoes/medicos/{id}/restricoes", medico.getId())
                        .with(farmaJwt()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.suspensoContingencia").value(false));

        // Com medicoId válido + lote -> 201 Created já CONCLUIDA, comprovada pela farmácia e com baixa direta no estoque
        AbrirSolicitacaoContingenciaRequest comMedico = new AbrirSolicitacaoContingenciaRequest(
                animal.getId(), null, "Indisponibilidade temporária do sistema",
                "Lançamento retroativo pela farmácia a pedido do médico em atendimento",
                "Formulário físico assinado",
                List.of(new ItemSolicitacaoCreateRequest(produtoComum.getId(), 2, null, loteComum.getId(), null)),
                "Emergência", medico.getId(), null, null, LocalDateTime.now().minusHours(3));
        mockMvc.perform(post("/api/v1/sfar/solicitacoes/contingencia")
                        .with(farmaJwt())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(comMedico)))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.status").value("CONCLUIDA"))
                .andExpect(jsonPath("$.contingencia").value(true))
                .andExpect(jsonPath("$.contingenciaRegularizada").value(true))
                .andExpect(jsonPath("$.medicoId").value(medico.getId()))
                .andExpect(jsonPath("$.setor").value("Emergência"))
                .andExpect(jsonPath("$.farmaceuticoCrf").value("CRF-PE 88100"))
                .andExpect(jsonPath("$.itens[0].quantidadeDispensada").value(2));
        assertThat(loteRepository.findById(loteComum.getId()).orElseThrow().getQuantidadeAtual()).isEqualTo(18);
    }

    @Test
    void deveLiberarExcessoDeReservaEmOutroLoteMesmoNaDispensacaoParcialDoKitEBloquearMedicoExcluido() throws Exception {
        // Cria segundo lote para produtoComum (Lote B com 10 unidades)
        Lote loteComumB = new Lote();
        loteComumB.setProduto(produtoComum);
        loteComumB.setNumeroLote("LOT-KIT-B");
        loteComumB.setFabricante("VetLab");
        loteComumB.setDataValidade(LocalDate.now().plusDays(120));
        loteComumB.setQuantidadeInicial(10);
        loteComumB.setQuantidadeAtual(10);
        loteComumB.setValorUnitarioCompra(new BigDecimal("15.00"));
        loteComumB.setSituacao(SituacaoLote.DISPONIVEL);
        loteComumB = loteRepository.save(loteComumB);

        AbrirKitCirurgicoRequest kitReq = new AbrirKitCirurgicoRequest(
                animal.getId(), LocalDateTime.now().plusDays(2), false, null, "Kit teste troca lote",
                List.of(
                        new ItemSolicitacaoCreateRequest(produtoComum.getId(), 5, null),
                        new ItemSolicitacaoCreateRequest(produtoControlado.getId(), 3, null)));
        MvcResult kitRes = mockMvc.perform(post("/api/v1/sfar/solicitacoes/kit-cirurgico")
                        .with(medicoJwt())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(kitReq)))
                .andExpect(status().isCreated())
                .andReturn();
        JsonNode kitJson = objectMapper.readTree(kitRes.getResponse().getContentAsString());
        long kitId = kitJson.get("id").asLong();
        long itemComumId = kitJson.get("itens").get(0).get("id").asLong();
        long itemCtrlId = kitJson.get("itens").get(1).get("id").asLong();

        // Reserva 5 unidades do itemComum no Lote A (loteComum: 20 -> 15)
        mockMvc.perform(post("/api/v1/sfar/solicitacoes/{id}/reservar-kit", kitId)
                        .with(farmaJwt())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(new ReservarKitRequest(List.of(
                                new ReservarKitRequest.ItemReservaRequest(itemComumId, loteComum.getId(), 5))))))
                .andExpect(status().isOk());
        assertThat(loteRepository.findById(loteComum.getId()).orElseThrow().getQuantidadeAtual()).isEqualTo(15);

        // Dispensa 5 do itemComum pelo Lote B (10 -> 5) e apenas 1 de 3 do controlado (atendimento parcial!)
        DispensarSolicitacaoRequest disp = new DispensarSolicitacaoRequest(
                List.of(
                        new DispensarItemRequest(itemComumId, loteComumB.getId(), 5, null),
                        new DispensarItemRequest(itemCtrlId, loteControlado.getId(), 1, "REC-PARC-01")),
                "Dispensado pelo lote B");
        mockMvc.perform(post("/api/v1/sfar/solicitacoes/{id}/dispensar", kitId)
                        .with(farmaJwt())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(disp)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("ATENDIDA_PARCIALMENTE"));

        // Lote A teve sua reserva de 5 liberada imediatamente (15 -> 20), sem baixa dupla!
        assertThat(loteRepository.findById(loteComum.getId()).orElseThrow().getQuantidadeAtual()).isEqualTo(20);
        assertThat(loteRepository.findById(loteComumB.getId()).orElseThrow().getQuantidadeAtual()).isEqualTo(5);

        // Segunda tentativa de disponibilizar retirada após atendimento parcial deve ser bloqueada (400)
        DispensarSolicitacaoRequest segundaDisp = new DispensarSolicitacaoRequest(
                List.of(new DispensarItemRequest(itemCtrlId, loteControlado.getId(), 1, "REC-PARC-02")),
                "Segunda tentativa");
        mockMvc.perform(post("/api/v1/sfar/solicitacoes/{id}/dispensar", kitId)
                        .with(farmaJwt())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(segundaDisp)))
                .andExpect(status().isBadRequest());

        // Médico excluído logicamente (deleted = true) recebe 403 imediatamente
        medico.setDeleted(true);
        medicoRepository.save(medico);
        mockMvc.perform(get("/api/v1/sfar/solicitacoes/minhas").with(medicoJwt()))
                .andExpect(status().isForbidden());
    }
}
