package br.edu.ufape.hvu.sfar.solicitacao.application;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.Collections;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.function.Function;
import java.util.stream.Collectors;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.data.domain.PageRequest;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import br.edu.ufape.hvu.exception.IdNotFoundException;
import br.edu.ufape.hvu.exception.ResourceNotFoundException;
import br.edu.ufape.hvu.exception.types.auth.ForbiddenOperationException;
import br.edu.ufape.hvu.model.Animal;
import br.edu.ufape.hvu.model.Medico;
import br.edu.ufape.hvu.model.Usuario;
import br.edu.ufape.hvu.sfar.estoque.application.EstoqueService;
import br.edu.ufape.hvu.sfar.estoque.domain.Lote;
import br.edu.ufape.hvu.sfar.farmaceutico.domain.Farmaceutico;
import br.edu.ufape.hvu.sfar.farmaceutico.domain.FarmaceuticoRepository;
import br.edu.ufape.hvu.sfar.produto.domain.Produto;
import br.edu.ufape.hvu.sfar.produto.domain.ProdutoRepository;
import br.edu.ufape.hvu.sfar.shared.domain.ExpedienteSfarPolicy;
import br.edu.ufape.hvu.sfar.shared.domain.PrazoUtilCalculator;
import br.edu.ufape.hvu.sfar.shared.domain.SfarDomainException;
import br.edu.ufape.hvu.sfar.shared.integration.AnimalLookupPort;
import br.edu.ufape.hvu.sfar.shared.integration.AnimalResumoSfar;
import br.edu.ufape.hvu.sfar.shared.integration.MedicoLookupPort;
import br.edu.ufape.hvu.sfar.shared.integration.MedicoResumoSfar;
import br.edu.ufape.hvu.sfar.solicitacao.domain.CategoriaSolicitacao;
import br.edu.ufape.hvu.sfar.solicitacao.domain.DispensacaoItem;
import br.edu.ufape.hvu.sfar.solicitacao.domain.DispensacaoItemRepository;
import br.edu.ufape.hvu.sfar.solicitacao.domain.HistoricoSolicitacao;
import br.edu.ufape.hvu.sfar.solicitacao.domain.HistoricoSolicitacaoRepository;
import br.edu.ufape.hvu.sfar.solicitacao.domain.ItemSolicitacao;
import br.edu.ufape.hvu.sfar.solicitacao.domain.ItemSolicitacaoRepository;
import br.edu.ufape.hvu.sfar.solicitacao.domain.ProtocoloContador;
import br.edu.ufape.hvu.sfar.solicitacao.domain.ProtocoloContadorRepository;
import br.edu.ufape.hvu.sfar.solicitacao.domain.Solicitacao;
import br.edu.ufape.hvu.sfar.solicitacao.domain.SolicitacaoRepository;
import br.edu.ufape.hvu.sfar.solicitacao.domain.StatusSolicitacao;
import br.edu.ufape.hvu.sfar.solicitacao.dto.AbrirSolicitacaoGeralRequest;
import br.edu.ufape.hvu.sfar.solicitacao.dto.CancelarSolicitacaoRequest;
import br.edu.ufape.hvu.sfar.solicitacao.dto.ConfirmarEntregaRequest;
import br.edu.ufape.hvu.sfar.solicitacao.dto.DispensarItemRequest;
import br.edu.ufape.hvu.sfar.solicitacao.dto.DispensarSolicitacaoRequest;
import br.edu.ufape.hvu.sfar.solicitacao.dto.ExpedienteStatusResponse;
import br.edu.ufape.hvu.sfar.solicitacao.dto.IndicadoresSolicitacaoResponse;
import br.edu.ufape.hvu.sfar.solicitacao.dto.IniciarAnaliseRequest;
import br.edu.ufape.hvu.sfar.solicitacao.dto.ItemSolicitacaoCreateRequest;
import br.edu.ufape.hvu.sfar.solicitacao.dto.ProrrogarRetiradaRequest;
import br.edu.ufape.hvu.sfar.solicitacao.dto.SolicitacaoDetalheResponse;
import br.edu.ufape.hvu.sfar.solicitacao.dto.SolicitacaoResumoResponse;
import br.edu.ufape.hvu.sfar.solicitacao.dto.UltimaSolicitacaoRepetirResponse;
import lombok.RequiredArgsConstructor;

@Service
@RequiredArgsConstructor
public class SolicitacaoService {

    private static final Logger log = LoggerFactory.getLogger(SolicitacaoService.class);
    public static final int JANELA_MEDIA_HISTORICA_DIAS = 90;

    private final SolicitacaoRepository solicitacaoRepository;
    private final ItemSolicitacaoRepository itemRepository;
    private final DispensacaoItemRepository dispensacaoRepository;
    private final HistoricoSolicitacaoRepository historicoRepository;
    private final ProtocoloContadorRepository protocoloContadorRepository;
    private final ProdutoRepository produtoRepository;
    private final FarmaceuticoRepository farmaceuticoRepository;
    private final MedicoLookupPort medicoLookupPort;
    private final AnimalLookupPort animalLookupPort;
    private final EstoqueService estoqueService;
    private final ExpedienteSfarPolicy expedientePolicy;
    private final PrazoUtilCalculator prazoUtilCalculator;
    private final SolicitacaoMapper mapper;

    public ExpedienteStatusResponse obterStatusExpediente() {
        LocalDateTime agora = LocalDateTime.now();
        boolean dentro = expedientePolicy.estaNoExpediente(agora);
        return new ExpedienteStatusResponse(
                dentro,
                agora,
                expedientePolicy.proximoInicioExpediente(agora)
        );
    }

    @Transactional(readOnly = true)
    public List<AnimalResumoSfar> pesquisarAnimais(String termo) {
        return animalLookupPort.pesquisarPorTermo(termo, 25);
    }

    @Transactional(readOnly = true)
    public List<MedicoResumoSfar> listarMedicos() {
        return medicoLookupPort.listarTodos();
    }

    @Transactional(readOnly = true)
    public IndicadoresSolicitacaoResponse calcularIndicadores() {
        long abertas = solicitacaoRepository.countByStatus(StatusSolicitacao.ABERTA);
        long emAnalise = solicitacaoRepository.countByStatus(StatusSolicitacao.EM_ANALISE);
        long disponiveis = solicitacaoRepository.countByStatus(StatusSolicitacao.DISPONIVEL_PARA_RETIRADA);
        long parciais = solicitacaoRepository.countByStatus(StatusSolicitacao.ATENDIDA_PARCIALMENTE);
        long concluidas = solicitacaoRepository.countByStatus(StatusSolicitacao.CONCLUIDA);
        long alertas = solicitacaoRepository.countByAlertaReservaPessoalTrueAndStatusIn(
                List.of(StatusSolicitacao.ABERTA, StatusSolicitacao.EM_ANALISE));

        return new IndicadoresSolicitacaoResponse(abertas, emAnalise, disponiveis, parciais, concluidas, alertas);
    }

    @Transactional(readOnly = true)
    public List<SolicitacaoResumoResponse> listarMinhas(
            String medicoUserId,
            String termo,
            CategoriaSolicitacao categoria,
            StatusSolicitacao status,
            LocalDate dataInicio,
            LocalDate dataFim) {
        Medico medico = buscarMedicoLogado(medicoUserId);
        return pesquisarSolicitacoes(termo, medico.getId(), categoria, status, dataInicio, dataFim);
    }

    @Transactional(readOnly = true)
    public List<SolicitacaoResumoResponse> listarTodas(
            String termo,
            Long medicoId,
            CategoriaSolicitacao categoria,
            StatusSolicitacao status,
            LocalDate dataInicio,
            LocalDate dataFim) {
        return pesquisarSolicitacoes(termo, medicoId, categoria, status, dataInicio, dataFim);
    }

    @Transactional(readOnly = true)
    public SolicitacaoDetalheResponse buscarDetalheParaMedico(Long id, String medicoUserId) {
        Medico medico = buscarMedicoLogado(medicoUserId);
        Solicitacao sol = solicitacaoRepository.findByIdWithDetalhes(id)
                .orElseThrow(() -> new IdNotFoundException(id, "Solicitação"));
        if (sol.getMedico().getId() != medico.getId()) {
            throw new ForbiddenOperationException("Você não tem permissão para visualizar solicitações de outro médico.");
        }
        return montarDetalhe(sol, false);
    }

    @Transactional(readOnly = true)
    public SolicitacaoDetalheResponse buscarDetalheParaFarmaceutico(Long id) {
        Solicitacao sol = solicitacaoRepository.findByIdWithDetalhes(id)
                .orElseThrow(() -> new IdNotFoundException(id, "Solicitação"));
        return montarDetalhe(sol, true);
    }

    @Transactional(readOnly = true)
    public UltimaSolicitacaoRepetirResponse buscarUltimaParaRepetir(
            String medicoUserId,
            CategoriaSolicitacao categoria) {
        Medico medico = buscarMedicoLogado(medicoUserId);
        CategoriaSolicitacao cat = categoria != null ? categoria : CategoriaSolicitacao.GERAL;
        List<Solicitacao> ultimas = solicitacaoRepository.findUltimasPorMedicoECategoria(
                medico.getId(), cat, PageRequest.of(0, 1));
        if (ultimas.isEmpty()) {
            throw new ResourceNotFoundException("Solicitação anterior", "categoria", cat.name());
        }
        Solicitacao origem = ultimas.get(0);
        List<ItemSolicitacao> itens = itemRepository.findAllBySolicitacaoIdWithProduto(origem.getId());
        List<UltimaSolicitacaoRepetirResponse.ItemRepetirResponse> itensAtivos = itens.stream()
                .filter(i -> i.getProduto().isAtivo())
                .map(i -> new UltimaSolicitacaoRepetirResponse.ItemRepetirResponse(
                        i.getProduto().getId(),
                        i.getProduto().getCodigo(),
                        i.getProduto().getNome(),
                        i.getProduto().getUnidadeMedida(),
                        i.getProduto().isControleEspecial(),
                        i.getProduto().isExigeReceituario(),
                        i.getQuantidadeSolicitada(),
                        i.getObservacao()
                ))
                .toList();

        if (itensAtivos.isEmpty()) {
            throw new SfarDomainException(
                    "Os itens da sua solicitação anterior estão inativos no catálogo atual.");
        }

        return new UltimaSolicitacaoRepetirResponse(
                origem.getId(),
                origem.getNumeroProtocolo(),
                origem.getAnimal() != null ? origem.getAnimal().getId() : null,
                origem.getAnimal() != null ? origem.getAnimal().getNome() : null,
                origem.getAnimal() != null ? origem.getAnimal().getCodigoProntuario() : null,
                origem.getObservacoesMedico(),
                itensAtivos
        );
    }

    @Transactional
    public SolicitacaoDetalheResponse abrirSolicitacaoGeral(
            AbrirSolicitacaoGeralRequest request,
            String medicoUserId) {
        Medico medico = buscarMedicoLogado(medicoUserId);

        Animal animal = null;
        if (request.animalId() != null) {
            animal = animalLookupPort.buscarEntidadePorId(request.animalId())
                    .orElseThrow(() -> new IdNotFoundException(request.animalId(), "Animal"));
        }

        Set<Long> produtosUnicos = new HashSet<>();
        Map<Long, Produto> produtosPorId = new HashMap<>();
        for (ItemSolicitacaoCreateRequest itemReq : request.itens()) {
            if (!produtosUnicos.add(itemReq.produtoId())) {
                throw new SfarDomainException("Não inclua o mesmo produto mais de uma vez na mesma solicitação.");
            }
            Produto produto = produtoRepository.findById(itemReq.produtoId())
                    .orElseThrow(() -> new IdNotFoundException(itemReq.produtoId(), "Produto"));
            if (!produto.isAtivo()) {
                throw new SfarDomainException("O produto " + produto.getNome() + " está inativo no catálogo.");
            }
            produtosPorId.put(produto.getId(), produto);
        }

        LocalDateTime agora = LocalDateTime.now();
        boolean foraExpediente = !expedientePolicy.estaNoExpediente(agora);

        Map<Long, Double> mediasHistoricas = consultarMediasHistoricas(
                medico.getId(), produtosUnicos, agora.minusDays(JANELA_MEDIA_HISTORICA_DIAS), null);
        boolean alertaReserva = request.itens().stream()
                .anyMatch(itemReq -> mapper.isAcimaMediaHistorica(
                        itemReq.quantidadeSolicitada(), mediasHistoricas.get(itemReq.produtoId())));

        String protocolo = gerarProximoProtocolo(agora.getYear());
        Solicitacao sol = Solicitacao.abrirGeral(
                protocolo,
                medico,
                animal,
                request.observacoesMedico(),
                foraExpediente,
                request.justificativaForaExpediente(),
                alertaReserva,
                request.justificativaReservaPessoal(),
                agora);

        for (ItemSolicitacaoCreateRequest itemReq : request.itens()) {
            Produto produto = produtosPorId.get(itemReq.produtoId());
            sol.adicionarItem(ItemSolicitacao.criar(produto, itemReq.quantidadeSolicitada(), itemReq.observacao()));
        }

        Solicitacao salva = solicitacaoRepository.save(sol);
        return montarDetalhe(salva, false);
    }

    @Transactional
    public SolicitacaoDetalheResponse iniciarAnalise(
            Long id,
            IniciarAnaliseRequest request,
            String farmaceuticoUserId) {
        Farmaceutico farmaceutico = buscarFarmaceuticoLogado(farmaceuticoUserId);
        Solicitacao sol = solicitacaoRepository.findByIdWithLock(id)
                .orElseThrow(() -> new IdNotFoundException(id, "Solicitação"));
        String obs = request != null ? request.observacoesFarmaceutico() : null;
        sol.iniciarAnalise(farmaceutico, obs, LocalDateTime.now());
        Solicitacao salva = solicitacaoRepository.save(sol);
        return montarDetalhe(salva, true);
    }

    @Transactional
    public SolicitacaoDetalheResponse dispensarItens(
            Long id,
            DispensarSolicitacaoRequest request,
            String farmaceuticoUserId) {
        Farmaceutico farmaceutico = buscarFarmaceuticoLogado(farmaceuticoUserId);
        Solicitacao sol = solicitacaoRepository.findByIdWithLock(id)
                .orElseThrow(() -> new IdNotFoundException(id, "Solicitação"));
        if (!sol.getStatus().isAnalisavelOuDispensavel()) {
            throw new SfarDomainException(
                    "A solicitação não pode ser dispensada no status atual (" + sol.getStatus() + ").");
        }

        List<ItemSolicitacao> itens = itemRepository.findAllBySolicitacaoIdWithProduto(sol.getId());
        Map<Long, ItemSolicitacao> itensPorId = itens.stream()
                .collect(Collectors.toMap(ItemSolicitacao::getId, Function.identity()));

        LocalDateTime agora = LocalDateTime.now();
        for (DispensarItemRequest dispReq : request.dispensacoes()) {
            ItemSolicitacao item = itensPorId.get(dispReq.itemSolicitacaoId());
            if (item == null) {
                throw new SfarDomainException(
                        "Item " + dispReq.itemSolicitacaoId() + " não pertence à solicitação " + sol.getNumeroProtocolo() + ".");
            }

            Lote loteDebitado = estoqueService.debitarParaDispensacao(
                    dispReq.loteId(),
                    dispReq.quantidadeDispensada(),
                    farmaceutico,
                    "Dispensação da solicitação " + sol.getNumeroProtocolo(),
                    dispReq.numeroReceituario() != null && !dispReq.numeroReceituario().isBlank()
                            ? "Receituário: " + dispReq.numeroReceituario().trim()
                            : null,
                    sol.getId());

            DispensacaoItem dispensacao = DispensacaoItem.criar(
                    item,
                    loteDebitado,
                    farmaceutico,
                    dispReq.quantidadeDispensada(),
                    dispReq.numeroReceituario(),
                    agora);
            item.registrarDispensacao(dispensacao);
            itemRepository.save(item);
        }

        LocalDateTime limiteRetirada = prazoUtilCalculator.calcularPrazoRetirada(agora);
        sol.registrarDispensacaoELiberarRetirada(
                farmaceutico,
                request.observacoesFarmaceutico(),
                limiteRetirada,
                agora);
        Solicitacao salva = solicitacaoRepository.save(sol);
        return montarDetalhe(salva, true);
    }

    @Transactional
    public SolicitacaoDetalheResponse prorrogarRetirada(
            Long id,
            ProrrogarRetiradaRequest request,
            String farmaceuticoUserId) {
        Farmaceutico farmaceutico = buscarFarmaceuticoLogado(farmaceuticoUserId);
        Solicitacao sol = solicitacaoRepository.findByIdWithLock(id)
                .orElseThrow(() -> new IdNotFoundException(id, "Solicitação"));
        LocalDateTime agora = LocalDateTime.now();
        LocalDateTime novoLimite = prazoUtilCalculator.prorrogarPrazoRetirada(sol.getDataLimiteRetirada(), agora);
        sol.prorrogarRetirada(farmaceutico, novoLimite, request.justificativa(), agora);
        Solicitacao salva = solicitacaoRepository.save(sol);
        return montarDetalhe(salva, true);
    }

    @Transactional
    public SolicitacaoDetalheResponse confirmarEntrega(
            Long id,
            ConfirmarEntregaRequest request,
            String farmaceuticoUserId) {
        Farmaceutico farmaceutico = buscarFarmaceuticoLogado(farmaceuticoUserId);
        Solicitacao sol = solicitacaoRepository.findByIdWithLock(id)
                .orElseThrow(() -> new IdNotFoundException(id, "Solicitação"));
        String obs = request != null ? request.observacao() : null;
        sol.confirmarEntrega(farmaceutico, obs, LocalDateTime.now());
        Solicitacao salva = solicitacaoRepository.save(sol);
        return montarDetalhe(salva, true);
    }

    @Transactional
    public SolicitacaoDetalheResponse confirmarRecebimento(
            Long id,
            ConfirmarEntregaRequest request,
            String medicoUserId) {
        Medico medico = buscarMedicoLogado(medicoUserId);
        Solicitacao sol = solicitacaoRepository.findByIdWithLock(id)
                .orElseThrow(() -> new IdNotFoundException(id, "Solicitação"));
        if (sol.getMedico().getId() != medico.getId()) {
            throw new ForbiddenOperationException("Somente o médico solicitante pode confirmar o recebimento.");
        }
        String obs = request != null ? request.observacao() : null;
        sol.confirmarRecebimento(medico, obs, LocalDateTime.now());
        Solicitacao salva = solicitacaoRepository.save(sol);
        return montarDetalhe(salva, false);
    }

    @Transactional
    public SolicitacaoDetalheResponse cancelarPeloMedico(
            Long id,
            CancelarSolicitacaoRequest request,
            String medicoUserId) {
        Medico medico = buscarMedicoLogado(medicoUserId);
        Solicitacao sol = solicitacaoRepository.findByIdWithLock(id)
                .orElseThrow(() -> new IdNotFoundException(id, "Solicitação"));
        if (sol.getMedico().getId() != medico.getId()) {
            throw new ForbiddenOperationException("Você não pode cancelar solicitações de outro médico.");
        }
        sol.cancelarPeloMedico(medico, request.motivo(), LocalDateTime.now());
        Solicitacao salva = solicitacaoRepository.save(sol);
        return montarDetalhe(salva, false);
    }

    @Transactional
    public SolicitacaoDetalheResponse cancelarPeloFarmaceutico(
            Long id,
            CancelarSolicitacaoRequest request,
            String farmaceuticoUserId) {
        Farmaceutico farmaceutico = buscarFarmaceuticoLogado(farmaceuticoUserId);
        Solicitacao sol = solicitacaoRepository.findByIdWithLock(id)
                .orElseThrow(() -> new IdNotFoundException(id, "Solicitação"));
        if (sol.getStatus().isTerminal()) {
            throw new SfarDomainException("A solicitação já está finalizada (" + sol.getStatus() + ").");
        }
        if (sol.getEntregueEm() != null) {
            throw new SfarDomainException("Não é possível cancelar uma solicitação já entregue.");
        }

        boolean houveEstorno = estornarDispensacoesAtivas(
                sol,
                farmaceutico,
                "Estorno por cancelamento da solicitação " + sol.getNumeroProtocolo(),
                request.motivo());

        sol.cancelarPeloFarmaceutico(farmaceutico, request.motivo(), houveEstorno, LocalDateTime.now());
        Solicitacao salva = solicitacaoRepository.save(sol);
        return montarDetalhe(salva, true);
    }

    @Transactional
    public int processarVencidasNaoRetiradas() {
        LocalDateTime agora = LocalDateTime.now();
        List<Solicitacao> vencidas = solicitacaoRepository.findSolicitacoesVencidasParaRetirada(agora);
        int processadas = 0;
        for (Solicitacao sol : vencidas) {
            Usuario responsavel = sol.getFarmaceutico() != null ? sol.getFarmaceutico() : sol.getMedico();
            estornarDispensacoesAtivas(
                    sol,
                    responsavel,
                    "Estorno automático por não retirada da solicitação " + sol.getNumeroProtocolo(),
                    "Prazo limite de retirada vencido.");
            sol.marcarVencidaNaoRetirada(responsavel, agora);
            solicitacaoRepository.save(sol);
            processadas++;
        }
        if (processadas > 0) {
            log.info("Rotina SFAR: {} solicitação(ões) canceladas por não retirada com estorno ao estoque.", processadas);
        }
        return processadas;
    }

    private boolean estornarDispensacoesAtivas(
            Solicitacao sol,
            Usuario responsavel,
            String motivo,
            String observacao) {
        List<DispensacaoItem> dispensacoes = dispensacaoRepository.findAllBySolicitacaoIdWithDetalhes(sol.getId());
        boolean houveEstorno = false;
        Set<ItemSolicitacao> itensAfetados = new HashSet<>();

        for (DispensacaoItem disp : dispensacoes) {
            if (disp.isEstornada()) {
                continue;
            }
            estoqueService.estornarDispensacao(
                    disp.getLote().getId(),
                    disp.getQuantidadeDispensada(),
                    responsavel,
                    motivo,
                    observacao,
                    sol.getId());
            disp.marcarEstornada();
            dispensacaoRepository.save(disp);
            itensAfetados.add(disp.getItemSolicitacao());
            houveEstorno = true;
        }

        for (ItemSolicitacao item : itensAfetados) {
            item.zerarDispensacoesEstornadas();
            itemRepository.save(item);
        }
        return houveEstorno;
    }

    private List<SolicitacaoResumoResponse> pesquisarSolicitacoes(
            String termo,
            Long medicoId,
            CategoriaSolicitacao categoria,
            StatusSolicitacao status,
            LocalDate dataInicio,
            LocalDate dataFim) {
        if (dataInicio != null && dataFim != null && dataInicio.isAfter(dataFim)) {
            throw new SfarDomainException("A data inicial não pode ser posterior à data final.");
        }
        String pattern = (termo == null || termo.isBlank())
                ? ""
                : "%" + termo.trim().toLowerCase(Locale.ROOT) + "%";
        LocalDateTime inicio = dataInicio != null ? dataInicio.atStartOfDay() : null;
        LocalDateTime fim = dataFim != null ? dataFim.atTime(23, 59, 59) : null;
        return solicitacaoRepository.pesquisarResumo(pattern, medicoId, categoria, status, inicio, fim);
    }

    private SolicitacaoDetalheResponse montarDetalhe(Solicitacao sol, boolean visaoFarmaceutico) {
        Solicitacao carregada = solicitacaoRepository.findByIdWithDetalhes(sol.getId()).orElse(sol);
        List<ItemSolicitacao> itens = itemRepository.findAllBySolicitacaoIdWithProduto(carregada.getId());
        List<DispensacaoItem> dispensacoes = dispensacaoRepository.findAllBySolicitacaoIdWithDetalhes(carregada.getId());
        List<HistoricoSolicitacao> historico = historicoRepository.findAllBySolicitacaoIdWithUsuario(carregada.getId());

        Map<Long, Integer> saldos = Collections.emptyMap();
        Map<Long, Double> medias = Collections.emptyMap();
        if (visaoFarmaceutico) {
            saldos = estoqueService.consultarSaldoDisponivelPorProdutos();
            List<Long> produtoIds = itens.stream().map(i -> i.getProduto().getId()).toList();
            if (!produtoIds.isEmpty()) {
                medias = consultarMediasHistoricas(
                        carregada.getMedico().getId(),
                        produtoIds,
                        carregada.getDataCriacao().minusDays(JANELA_MEDIA_HISTORICA_DIAS),
                        carregada.getId());
            }
        }

        return mapper.toDetalheResponse(carregada, itens, dispensacoes, historico, visaoFarmaceutico, saldos, medias);
    }

    private Map<Long, Double> consultarMediasHistoricas(
            Long medicoId,
            java.util.Collection<Long> produtoIds,
            LocalDateTime desde,
            Long excluirSolicitacaoId) {
        if (produtoIds == null || produtoIds.isEmpty()) {
            return Collections.emptyMap();
        }
        Map<Long, Double> medias = new HashMap<>();
        for (Object[] row : itemRepository.calcularMediaHistoricaPorMedicoEProdutos(
                medicoId, produtoIds, desde, excluirSolicitacaoId)) {
            Long prodId = ((Number) row[0]).longValue();
            Double media = ((Number) row[1]).doubleValue();
            medias.put(prodId, media);
        }
        return medias;
    }

    private String gerarProximoProtocolo(int ano) {
        ProtocoloContador contador = protocoloContadorRepository.findByAnoWithLock(ano)
                .orElseGet(() -> {
                    try {
                        return protocoloContadorRepository.saveAndFlush(new ProtocoloContador(ano, 0));
                    } catch (DataIntegrityViolationException ex) {
                        return protocoloContadorRepository.findByAnoWithLock(ano).orElseThrow();
                    }
                });
        String protocolo = contador.proximoProtocolo();
        protocoloContadorRepository.save(contador);
        return protocolo;
    }

    private Medico buscarMedicoLogado(String userId) {
        return medicoLookupPort.buscarEntidadePorUserId(userId)
                .orElseThrow(() -> new ResourceNotFoundException("Médico", "userId", userId));
    }

    private Farmaceutico buscarFarmaceuticoLogado(String userId) {
        return farmaceuticoRepository.findByUserId(userId)
                .orElseThrow(() -> new ResourceNotFoundException("Farmacêutico", "userId", userId));
    }
}
