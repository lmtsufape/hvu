package br.edu.ufape.hvu.sfar.solicitacao.application;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.function.Function;
import java.util.stream.Collectors;
import com.fasterxml.jackson.databind.ObjectMapper;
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
import br.edu.ufape.hvu.sfar.estoque.domain.LoteRepository;
import br.edu.ufape.hvu.sfar.farmaceutico.domain.Farmaceutico;
import br.edu.ufape.hvu.sfar.farmaceutico.domain.FarmaceuticoRepository;
import br.edu.ufape.hvu.sfar.notificacao.application.NotificacaoService;
import br.edu.ufape.hvu.sfar.notificacao.domain.TipoReferenciaNotificacao;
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
import br.edu.ufape.hvu.sfar.solicitacao.domain.ConferenciaDevolucaoItem;
import br.edu.ufape.hvu.sfar.solicitacao.domain.ConferenciaDevolucaoItemRepository;
import br.edu.ufape.hvu.sfar.solicitacao.domain.DestinacaoItem;
import br.edu.ufape.hvu.sfar.solicitacao.domain.DevolucaoItemMedico;
import br.edu.ufape.hvu.sfar.solicitacao.domain.DevolucaoItemMedicoRepository;
import br.edu.ufape.hvu.sfar.solicitacao.domain.DispensacaoItem;
import br.edu.ufape.hvu.sfar.solicitacao.domain.DispensacaoItemRepository;
import br.edu.ufape.hvu.sfar.solicitacao.domain.HistoricoSolicitacao;
import br.edu.ufape.hvu.sfar.solicitacao.domain.HistoricoSolicitacaoRepository;
import br.edu.ufape.hvu.sfar.solicitacao.domain.ItemSolicitacao;
import br.edu.ufape.hvu.sfar.solicitacao.domain.ItemSolicitacaoRepository;
import br.edu.ufape.hvu.sfar.solicitacao.domain.ProtocoloContador;
import br.edu.ufape.hvu.sfar.solicitacao.domain.ProtocoloContadorRepository;
import br.edu.ufape.hvu.sfar.solicitacao.domain.ReservaKitItem;
import br.edu.ufape.hvu.sfar.solicitacao.domain.ReservaKitItemRepository;
import br.edu.ufape.hvu.sfar.solicitacao.domain.Solicitacao;
import br.edu.ufape.hvu.sfar.solicitacao.domain.SolicitacaoRepository;
import br.edu.ufape.hvu.sfar.solicitacao.domain.StatusSolicitacao;
import br.edu.ufape.hvu.sfar.solicitacao.dto.AbrirKitCirurgicoRequest;
import br.edu.ufape.hvu.sfar.solicitacao.dto.AbrirSolicitacaoContingenciaRequest;
import br.edu.ufape.hvu.sfar.solicitacao.dto.AbrirSolicitacaoControladoRequest;
import br.edu.ufape.hvu.sfar.solicitacao.dto.AbrirSolicitacaoGeralRequest;
import br.edu.ufape.hvu.sfar.solicitacao.dto.AutorizarUrgenciaKitRequest;
import br.edu.ufape.hvu.sfar.solicitacao.dto.CancelarSolicitacaoRequest;
import br.edu.ufape.hvu.sfar.solicitacao.dto.ConferirDevolucaoRequest;
import br.edu.ufape.hvu.sfar.solicitacao.dto.ConfirmarEntregaRequest;
import br.edu.ufape.hvu.sfar.solicitacao.dto.DispensarItemRequest;
import br.edu.ufape.hvu.sfar.solicitacao.dto.DispensarSolicitacaoRequest;
import br.edu.ufape.hvu.sfar.solicitacao.dto.ExpedienteStatusResponse;
import br.edu.ufape.hvu.sfar.solicitacao.dto.IndicadoresSolicitacaoResponse;
import br.edu.ufape.hvu.sfar.solicitacao.dto.IniciarAnaliseRequest;
import br.edu.ufape.hvu.sfar.solicitacao.dto.ItemSolicitacaoCreateRequest;
import br.edu.ufape.hvu.sfar.solicitacao.dto.PacienteAvulsoDados;
import br.edu.ufape.hvu.sfar.solicitacao.dto.ProrrogarDevolucaoKitRequest;
import br.edu.ufape.hvu.sfar.solicitacao.dto.ProrrogarRetiradaRequest;
import br.edu.ufape.hvu.sfar.solicitacao.dto.RegistrarDevolucaoMedicoRequest;
import br.edu.ufape.hvu.sfar.solicitacao.dto.RegularizarContingenciaRequest;
import br.edu.ufape.hvu.sfar.solicitacao.dto.ReservarKitRequest;
import br.edu.ufape.hvu.sfar.solicitacao.dto.RestricoesMedicoResponse;
import br.edu.ufape.hvu.sfar.solicitacao.dto.SolicitacaoDetalheResponse;
import br.edu.ufape.hvu.sfar.solicitacao.dto.SolicitacaoDevolvivelResponse;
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
    private final ReservaKitItemRepository reservaKitRepository;
    private final DevolucaoItemMedicoRepository devolucaoMedicoRepository;
    private final ConferenciaDevolucaoItemRepository conferenciaRepository;
    private final HistoricoSolicitacaoRepository historicoRepository;
    private final ProtocoloContadorRepository protocoloContadorRepository;
    private final ProdutoRepository produtoRepository;
    private final LoteRepository loteRepository;
    private final FarmaceuticoRepository farmaceuticoRepository;
    private final MedicoLookupPort medicoLookupPort;
    private final AnimalLookupPort animalLookupPort;
    private final EstoqueService estoqueService;
    private final ExpedienteSfarPolicy expedientePolicy;
    private final PrazoUtilCalculator prazoUtilCalculator;
    private final SolicitacaoMapper mapper;
    private final NotificacaoService notificacaoService;
    private final ObjectMapper objectMapper;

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
    public List<String> listarSetoresUtilizados() {
        return solicitacaoRepository.findDistinctSetores();
    }

    @Transactional(readOnly = true)
    public RestricoesMedicoResponse consultarRestricoesMedico(String medicoUserId) {
        Medico medico = buscarMedicoLogado(medicoUserId);
        return consultarRestricoesPorMedicoId(medico.getId());
    }

    @Transactional(readOnly = true)
    public RestricoesMedicoResponse consultarRestricoesPorMedicoId(Long medicoId) {
        medicoLookupPort.buscarEntidadePorId(medicoId)
                .orElseThrow(() -> new IdNotFoundException(medicoId, "Médico"));
        LocalDateTime agora = LocalDateTime.now();
        // Contingência permanece sempre aberta para o médico (sem suspensão); apenas kits atrasados restringem novos kits
        List<String> kitsAtrasados = solicitacaoRepository.findKitsAtrasadosPorMedico(medicoId, agora)
                .stream().map(Solicitacao::getNumeroProtocolo).toList();
        return new RestricoesMedicoResponse(
                false,
                List.of(),
                !kitsAtrasados.isEmpty(),
                kitsAtrasados
        );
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
        long kitsDevolucao = solicitacaoRepository.countByStatusIn(
                List.of(StatusSolicitacao.AGUARDANDO_DEVOLUCAO_KIT, StatusSolicitacao.CONFERENCIA_KIT));
        long contingenciasPendentes = solicitacaoRepository.countContingenciasPendentes();

        return new IndicadoresSolicitacaoResponse(
                abertas, emAnalise, disponiveis, parciais, concluidas, alertas, kitsDevolucao, contingenciasPendentes);
    }

    @Transactional(readOnly = true)
    public List<SolicitacaoResumoResponse> listarMinhas(
            String medicoUserId,
            String termo,
            CategoriaSolicitacao categoria,
            StatusSolicitacao status,
            String setor,
            LocalDate dataInicio,
            LocalDate dataFim,
            boolean somenteContingencia,
            boolean somenteDevolucoes) {
        Medico medico = buscarMedicoLogado(medicoUserId);
        return pesquisarSolicitacoes(
                termo, medico.getId(), categoria, status, setor, dataInicio, dataFim, somenteContingencia, somenteDevolucoes)
                .stream()
                .map(r -> new SolicitacaoResumoResponse(
                        r.id(),
                        r.numeroProtocolo(),
                        r.categoria(),
                        r.status(),
                        r.contingencia(),
                        r.foraExpediente(),
                        false,
                        r.dataCriacao(),
                        r.dataLimiteRetirada(),
                        r.entregueEm(),
                        r.medicoId(),
                        r.medicoNome(),
                        r.medicoCrmv(),
                        r.setor(),
                        r.animalNome(),
                        r.animalProntuario(),
                        r.quantidadeItens()))
                .toList();
    }

    @Transactional(readOnly = true)
    public List<SolicitacaoResumoResponse> listarTodas(
            String termo,
            Long medicoId,
            CategoriaSolicitacao categoria,
            StatusSolicitacao status,
            String setor,
            LocalDate dataInicio,
            LocalDate dataFim,
            boolean somenteContingencia,
            boolean somenteDevolucoes) {
        return pesquisarSolicitacoes(
                termo, medicoId, categoria, status, setor, dataInicio, dataFim, somenteContingencia, somenteDevolucoes);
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
                .filter(i -> {
                    if (cat == CategoriaSolicitacao.GERAL) {
                        return !i.getProduto().isControleEspecial();
                    }
                    if (cat == CategoriaSolicitacao.MEDICAMENTOS_CONTROLADOS) {
                        return i.getProduto().isControleEspecial();
                    }
                    return true;
                })
                .map(i -> new UltimaSolicitacaoRepetirResponse.ItemRepetirResponse(
                        i.getProduto().getId(),
                        i.getProduto().getCodigo(),
                        i.getProduto().getNome(),
                        i.getProduto().getUnidadeConsumo(),
                        i.getProduto().isControleEspecial(),
                        i.getProduto().isExigeReceituario(),
                        i.getQuantidadeSolicitada(),
                        i.getObservacao(),
                        i.getProduto().isFracionavel(),
                        i.getProduto().getConteudoPorUnidade(),
                        i.getProduto().getUnidadeConteudo()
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
                origem.getPacienteAvulso(),
                origem.getSetor(),
                origem.getObservacoesMedico(),
                itensAtivos
        );
    }

    @Transactional(readOnly = true)
    public List<SolicitacaoDevolvivelResponse> listarDevolviveisMedico(String medicoUserId) {
        Medico medico = buscarMedicoLogado(medicoUserId);
        List<Solicitacao> candidatas = solicitacaoRepository.findDevolviveisPorMedico(medico.getId());
        List<SolicitacaoDevolvivelResponse> result = new ArrayList<>();

        for (Solicitacao sol : candidatas) {
            List<DispensacaoItem> dispensacoes = dispensacaoRepository.findAllBySolicitacaoIdWithDetalhes(sol.getId())
                    .stream().filter(d -> !d.isEstornada()).toList();
            if (dispensacoes.isEmpty()) {
                continue;
            }
            Map<String, BigDecimal> jaConferidoPorItemELote = mapearJaConferidoPorItemELote(sol.getId());
            // Agrupa dispensações ativas por (itemSolicitacaoId, loteId) descontando o já conferido
            Map<String, List<DispensacaoItem>> agrupado = dispensacoes.stream()
                    .collect(Collectors.groupingBy(d -> d.getItemSolicitacao().getId() + "|" + d.getLote().getId()));
            List<SolicitacaoDevolvivelResponse.ItemDispensadoDevolucaoResponse> itensDto = new ArrayList<>();
            for (Map.Entry<String, List<DispensacaoItem>> entry : agrupado.entrySet()) {
                List<DispensacaoItem> grupo = entry.getValue();
                DispensacaoItem ref = grupo.get(0);
                ItemSolicitacao item = ref.getItemSolicitacao();
                BigDecimal totalDisp = grupo.stream()
                        .map(DispensacaoItem::getQuantidadeDispensada)
                        .reduce(BigDecimal.ZERO, BigDecimal::add);
                BigDecimal restanteDevolvivel = totalDisp.subtract(jaConferidoPorItemELote.getOrDefault(entry.getKey(), BigDecimal.ZERO));
                if (restanteDevolvivel.compareTo(BigDecimal.ZERO) <= 0) {
                    continue;
                }
                itensDto.add(new SolicitacaoDevolvivelResponse.ItemDispensadoDevolucaoResponse(
                        item.getId(),
                        item.getProduto().getId(),
                        item.getProduto().getCodigo(),
                        item.getProduto().getNome(),
                        ref.getLote().getUnidadeConsumo(),
                        item.getProduto().isControleEspecial(),
                        item.getProduto().isExigeReceituario(),
                        ref.getLote().getId(),
                        ref.getLote().getNumeroLote(),
                        ref.getLote().getDataValidade(),
                        restanteDevolvivel,
                        ref.getLote().isFracionavel(),
                        ref.getLote().getUnidadeConteudo()
                ));
            }
            if (itensDto.isEmpty()) {
                continue;
            }
            result.add(new SolicitacaoDevolvivelResponse(
                    sol.getId(),
                    sol.getNumeroProtocolo(),
                    sol.getCategoria(),
                    sol.getStatus(),
                    sol.getDataCriacao(),
                    sol.getDataProcedimento(),
                    sol.getDataLimiteDevolucaoKit(),
                    sol.getSetor(),
                    sol.obterIdentificacaoPaciente(),
                    sol.getAnimal() != null ? sol.getAnimal().getCodigoProntuario() : null,
                    itensDto
            ));
        }
        return result;
    }

    @Transactional
    public SolicitacaoDetalheResponse abrirSolicitacaoGeral(
            AbrirSolicitacaoGeralRequest request,
            String medicoUserId) {
        Medico medico = buscarMedicoLogado(medicoUserId);
        Animal animal = resolverAnimal(request.animalId());
        Map<Long, Produto> produtosPorId = validarECarregarProdutos(request.itens(), PoliticaControleEspecial.APENAS_NORMAIS);

        LocalDateTime agora = LocalDateTime.now();
        boolean foraExpediente = !expedientePolicy.estaNoExpediente(agora);
        boolean alertaReserva = verificarAlertaReserva(medico.getId(), request.itens(), produtosPorId.keySet(), agora);

        String protocolo = gerarProximoProtocolo(agora.getYear());
        Solicitacao sol = Solicitacao.abrirGeral(
                protocolo, medico, animal, request.observacoesMedico(),
                foraExpediente, request.justificativaForaExpediente(),
                alertaReserva, request.justificativaReservaPessoal(), agora);
        sol.definirSetor(request.setor());
        aplicarPacienteAvulso(sol, request.pacienteAvulso(), request.pacienteAvulsoDados());
        adicionarItens(sol, request.itens(), produtosPorId);

        Solicitacao salva = solicitacaoRepository.save(sol);
        notificacaoService.notificarFarmaceuticos(
                "Nova solicitação geral: " + salva.getNumeroProtocolo(),
                "O(a) médico(a) " + medico.getNome() + " abriu a solicitação " + salva.getNumeroProtocolo() + ".",
                TipoReferenciaNotificacao.SOLICITACAO,
                salva.getId(),
                false);
        return montarDetalhe(salva, false);
    }

    @Transactional
    public SolicitacaoDetalheResponse abrirSolicitacaoControlados(
            AbrirSolicitacaoControladoRequest request,
            String medicoUserId) {
        Medico medico = buscarMedicoLogado(medicoUserId);
        Animal animal = resolverAnimal(request.animalId());
        Map<Long, Produto> produtosPorId = validarECarregarProdutos(request.itens(), PoliticaControleEspecial.APENAS_CONTROLADOS);

        LocalDateTime agora = LocalDateTime.now();
        boolean foraExpediente = !expedientePolicy.estaNoExpediente(agora);
        boolean alertaReserva = verificarAlertaReserva(medico.getId(), request.itens(), produtosPorId.keySet(), agora);

        String protocolo = gerarProximoProtocolo(agora.getYear());
        Solicitacao sol = Solicitacao.abrirControlados(
                protocolo, medico, animal, request.observacoesMedico(),
                foraExpediente, request.justificativaForaExpediente(),
                alertaReserva, request.justificativaReservaPessoal(), agora);
        sol.definirSetor(request.setor());
        aplicarPacienteAvulso(sol, request.pacienteAvulso(), request.pacienteAvulsoDados());
        adicionarItens(sol, request.itens(), produtosPorId);

        Solicitacao salva = solicitacaoRepository.save(sol);
        notificacaoService.notificarFarmaceuticos(
                "Nova requisição de controlados: " + salva.getNumeroProtocolo(),
                "O(a) médico(a) " + medico.getNome() + " solicitou medicamentos controlados ("
                        + salva.getNumeroProtocolo() + ").",
                TipoReferenciaNotificacao.SOLICITACAO,
                salva.getId(),
                false);
        return montarDetalhe(salva, false);
    }

    @Transactional
    public SolicitacaoDetalheResponse abrirSolicitacaoContingencia(
            AbrirSolicitacaoContingenciaRequest request,
            String medicoUserId) {
        return abrirSolicitacaoContingencia(request, medicoUserId, false);
    }

    @Transactional
    public SolicitacaoDetalheResponse abrirSolicitacaoContingencia(
            AbrirSolicitacaoContingenciaRequest request,
            String userId,
            boolean abertoPorFarmaceutico) {
        Medico medico;
        Farmaceutico farmaceuticoResponsavel = null;
        Usuario autorRegistro;
        if (abertoPorFarmaceutico) {
            if (request.medicoId() == null) {
                throw new SfarDomainException("Selecione o médico responsável pela solicitação em contingência.");
            }
            farmaceuticoResponsavel = buscarFarmaceuticoLogado(userId);
            medico = medicoLookupPort.buscarEntidadePorId(request.medicoId())
                    .orElseThrow(() -> new IdNotFoundException(request.medicoId(), "Médico"));
            autorRegistro = farmaceuticoResponsavel;
        } else {
            medico = buscarMedicoLogado(userId);
            autorRegistro = medico;
        }

        LocalDateTime agora = LocalDateTime.now();
        if (request.dataHoraOcorrencia() != null && request.dataHoraOcorrencia().isAfter(agora.plusMinutes(5))) {
            throw new SfarDomainException("A data e hora da ocorrência em contingência não pode estar no futuro.");
        }

        CategoriaSolicitacao categoria = request.categoria();
        if (categoria == CategoriaSolicitacao.KIT_CIRURGICO) {
            throw new SfarDomainException(
                    "Para kits cirúrgicos urgentes, utilize o fluxo de Kit Cirúrgico com indicação de urgência.");
        }
        Animal animal = resolverAnimal(request.animalId());
        PoliticaControleEspecial politica = categoria == CategoriaSolicitacao.MEDICAMENTOS_CONTROLADOS
                ? PoliticaControleEspecial.APENAS_CONTROLADOS
                : PoliticaControleEspecial.AMBOS;
        Map<Long, Produto> produtosPorId = validarECarregarProdutos(request.itens(), politica);

        if (categoria == null) {
            boolean todosControlados = produtosPorId.values().stream().allMatch(Produto::isControleEspecial);
            categoria = todosControlados ? CategoriaSolicitacao.MEDICAMENTOS_CONTROLADOS : CategoriaSolicitacao.GERAL;
        }
        boolean foraExpediente = !expedientePolicy.estaNoExpediente(agora);
        LocalDateTime prazoRegularizacao = prazoUtilCalculator.calcularPrazoRegularizacaoContingencia(agora);
        LocalDateTime ocorrencia = request.dataHoraOcorrencia() != null ? request.dataHoraOcorrencia() : agora;

        String protocolo = gerarProximoProtocolo(agora.getYear());
        Solicitacao sol = Solicitacao.abrirContingencia(
                protocolo,
                medico,
                animal,
                categoria,
                request.motivoContingencia(),
                request.justificativaContingencia(),
                prazoRegularizacao,
                request.observacoesMedico(),
                foraExpediente,
                agora,
                ocorrencia,
                autorRegistro,
                farmaceuticoResponsavel);
        sol.definirSetor(request.setor());
        aplicarPacienteAvulso(sol, request.pacienteAvulso(), request.pacienteAvulsoDados());
        adicionarItens(sol, request.itens(), produtosPorId);

        Solicitacao salva = solicitacaoRepository.save(sol);
        if (abertoPorFarmaceutico) {
            List<ItemSolicitacaoCreateRequest> itensComLote = request.itens().stream()
                    .filter(i -> i.loteId() != null)
                    .sorted(Comparator.comparing(ItemSolicitacaoCreateRequest::loteId)
                            .thenComparing(ItemSolicitacaoCreateRequest::produtoId))
                    .toList();
            if (!itensComLote.isEmpty()) {
                List<ItemSolicitacao> itensSalvos = itemRepository.findAllBySolicitacaoIdWithProduto(salva.getId());
                Map<Long, ItemSolicitacao> itemPorProduto = itensSalvos.stream()
                        .collect(Collectors.toMap(i -> i.getProduto().getId(), Function.identity()));
                for (ItemSolicitacaoCreateRequest itemReq : itensComLote) {
                    ItemSolicitacao item = itemPorProduto.get(itemReq.produtoId());
                    if (item == null) {
                        continue;
                    }
                    String obsReceituario = itemReq.numeroReceituario() != null && !itemReq.numeroReceituario().isBlank()
                            ? "Receituário: " + itemReq.numeroReceituario().trim()
                            : null;
                    Lote loteFinal = estoqueService.debitarParaDispensacao(
                            itemReq.loteId(),
                            itemReq.quantidadeSolicitada(),
                            farmaceuticoResponsavel,
                            "Dispensação retroativa em contingência " + salva.getNumeroProtocolo(),
                            obsReceituario,
                            salva.getId());
                    DispensacaoItem dispensacao = DispensacaoItem.criar(
                            item,
                            loteFinal,
                            farmaceuticoResponsavel,
                            itemReq.quantidadeSolicitada(),
                            itemReq.numeroReceituario(),
                            ocorrencia);
                    item.registrarDispensacao(dispensacao);
                    itemRepository.save(item);
                }
            }
            notificacaoService.notificarUsuario(
                    medico,
                    "Contingência registrada pela farmácia: " + salva.getNumeroProtocolo(),
                    "A farmácia registrou e comprovou o atendimento retroativo em contingência "
                            + salva.getNumeroProtocolo() + " em seu nome (" + request.motivoContingencia().trim() + ").",
                    TipoReferenciaNotificacao.CONTINGENCIA,
                    salva.getId());
        } else {
            notificacaoService.notificarFarmaceuticos(
                    "Contingência registrada aguardando comprovação: " + salva.getNumeroProtocolo(),
                    "Dr(a). " + medico.getNome() + " registrou atendimento retroativo em contingência ("
                            + request.motivoContingencia().trim() + "). Acesse para comprovar e dar baixa nos lotes.",
                    TipoReferenciaNotificacao.CONTINGENCIA,
                    salva.getId(),
                    false);
        }
        return montarDetalhe(salva, abertoPorFarmaceutico);
    }

    @Transactional
    public SolicitacaoDetalheResponse regularizarContingencia(
            Long id,
            RegularizarContingenciaRequest request,
            String userId,
            boolean visaoFarmaceutico) {
        if (!visaoFarmaceutico) {
            throw new ForbiddenOperationException("Somente o farmacêutico pode comprovar uma solicitação em contingência.");
        }
        Solicitacao sol = solicitacaoRepository.findByIdWithLock(id)
                .orElseThrow(() -> new IdNotFoundException(id, "Solicitação"));
        Farmaceutico farmaceutico = buscarFarmaceuticoLogado(userId);
        LocalDateTime agora = LocalDateTime.now();

        if (request.dispensacoes() != null && !request.dispensacoes().isEmpty()) {
            List<ItemSolicitacao> itens = itemRepository.findAllBySolicitacaoIdWithProduto(sol.getId());
            Map<Long, ItemSolicitacao> itensPorId = itens.stream()
                    .collect(Collectors.toMap(ItemSolicitacao::getId, Function.identity()));
            List<DispensarItemRequest> ordenadas = request.dispensacoes().stream()
                    .sorted(Comparator.comparing(DispensarItemRequest::loteId)
                            .thenComparing(DispensarItemRequest::itemSolicitacaoId))
                    .toList();
            for (DispensarItemRequest dispReq : ordenadas) {
                ItemSolicitacao item = itensPorId.get(dispReq.itemSolicitacaoId());
                if (item == null) {
                    throw new SfarDomainException(
                            "Item " + dispReq.itemSolicitacaoId() + " não pertence à solicitação " + sol.getNumeroProtocolo() + ".");
                }
                String obsReceituario = dispReq.numeroReceituario() != null && !dispReq.numeroReceituario().isBlank()
                        ? "Receituário: " + dispReq.numeroReceituario().trim()
                        : null;
                Lote loteFinal = estoqueService.debitarParaDispensacao(
                        dispReq.loteId(),
                        dispReq.quantidadeDispensada(),
                        farmaceutico,
                        "Baixa retroativa na comprovação da contingência " + sol.getNumeroProtocolo(),
                        obsReceituario,
                        sol.getId());
                DispensacaoItem dispensacao = DispensacaoItem.criar(
                        item,
                        loteFinal,
                        farmaceutico,
                        dispReq.quantidadeDispensada(),
                        dispReq.numeroReceituario(),
                        sol.getDataHoraOcorrencia() != null ? sol.getDataHoraOcorrencia() : agora);
                item.registrarDispensacao(dispensacao);
                itemRepository.save(item);
            }
        }

        sol.regularizarContingencia(farmaceutico, request.observacao(), agora);
        Solicitacao salva = solicitacaoRepository.save(sol);
        notificacaoService.notificarUsuario(
                salva.getMedico(),
                "Contingência comprovada pela farmácia: " + salva.getNumeroProtocolo(),
                "A farmácia comprovou o registro de contingência " + salva.getNumeroProtocolo() + ".",
                TipoReferenciaNotificacao.CONTINGENCIA,
                salva.getId());
        return montarDetalhe(salva, true);
    }

    @Transactional
    public SolicitacaoDetalheResponse abrirKitCirurgico(
            AbrirKitCirurgicoRequest request,
            String medicoUserId) {
        Medico medico = buscarMedicoLogado(medicoUserId);
        LocalDateTime agora = LocalDateTime.now();

        List<Solicitacao> kitsAtrasados = solicitacaoRepository.findKitsAtrasadosPorMedico(medico.getId(), agora);
        if (!kitsAtrasados.isEmpty()) {
            String lista = kitsAtrasados.stream().map(Solicitacao::getNumeroProtocolo).collect(Collectors.joining(", "));
            throw new SfarDomainException(
                    "Novas solicitações de kit cirúrgico estão temporariamente suspensas até a devolução dos kits em atraso: "
                            + lista + ".");
        }

        if (request.dataProcedimento().isBefore(agora)) {
            throw new SfarDomainException("A data e o horário do procedimento não podem estar no passado.");
        }

        boolean possuiAntecedencia = prazoUtilCalculator.possuiAntecedenciaMinimaKit(agora, request.dataProcedimento());
        boolean urgencia = request.urgenciaKit() || !possuiAntecedencia;
        if (!possuiAntecedencia && (request.justificativaUrgenciaKit() == null || request.justificativaUrgenciaKit().isBlank())) {
            throw new SfarDomainException(
                    "Kits cirúrgicos exigem 24 horas de antecedência. Para urgência, informe a justificativa para autorização da farmácia.");
        }

        Animal animal = resolverAnimal(request.animalId());
        Map<Long, Produto> produtosPorId = validarECarregarProdutos(request.itens(), PoliticaControleEspecial.AMBOS);

        boolean foraExpediente = !expedientePolicy.estaNoExpediente(agora);
        LocalDateTime prazoMontagem = prazoUtilCalculator.calcularPrazoMontagemKit(agora);

        String protocolo = gerarProximoProtocolo(agora.getYear());
        Solicitacao sol = Solicitacao.abrirKitCirurgico(
                protocolo,
                medico,
                animal,
                request.dataProcedimento(),
                prazoMontagem,
                urgencia,
                request.justificativaUrgenciaKit(),
                request.observacoesMedico(),
                foraExpediente,
                agora);
        sol.definirSetor(request.setor());
        aplicarPacienteAvulso(sol, request.pacienteAvulso(), request.pacienteAvulsoDados());
        adicionarItens(sol, request.itens(), produtosPorId);

        Solicitacao salva = solicitacaoRepository.save(sol);
        notificacaoService.notificarFarmaceuticos(
                (urgencia ? "Kit cirúrgico urgente: " : "Novo kit cirúrgico: ") + salva.getNumeroProtocolo(),
                "O(a) médico(a) " + medico.getNome() + " solicitou o kit " + salva.getNumeroProtocolo() + ".",
                TipoReferenciaNotificacao.SOLICITACAO,
                salva.getId(),
                false);
        return montarDetalhe(salva, false);
    }

    @Transactional
    public SolicitacaoDetalheResponse autorizarUrgenciaKit(
            Long id,
            AutorizarUrgenciaKitRequest request,
            String farmaceuticoUserId) {
        Farmaceutico farmaceutico = buscarFarmaceuticoLogado(farmaceuticoUserId);
        Solicitacao sol = solicitacaoRepository.findByIdWithLock(id)
                .orElseThrow(() -> new IdNotFoundException(id, "Solicitação"));
        String obs = request != null ? request.observacao() : null;
        sol.autorizarUrgenciaKit(farmaceutico, obs, LocalDateTime.now());
        Solicitacao salva = solicitacaoRepository.save(sol);
        return montarDetalhe(salva, true);
    }

    @Transactional
    public SolicitacaoDetalheResponse reservarKit(
            Long id,
            ReservarKitRequest request,
            String farmaceuticoUserId) {
        Farmaceutico farmaceutico = buscarFarmaceuticoLogado(farmaceuticoUserId);
        Solicitacao sol = solicitacaoRepository.findByIdWithLock(id)
                .orElseThrow(() -> new IdNotFoundException(id, "Solicitação"));
        if (sol.getCategoria() != CategoriaSolicitacao.KIT_CIRURGICO) {
            throw new SfarDomainException("A reserva de estoque é exclusiva para solicitações de kit cirúrgico.");
        }
        if (!sol.getStatus().isAnalisavelOuDispensavel() || sol.getEntregueEm() != null) {
            throw new SfarDomainException("Não é possível reservar itens no status atual (" + sol.getStatus() + ").");
        }

        List<ItemSolicitacao> itens = itemRepository.findAllBySolicitacaoIdWithProduto(sol.getId());
        Map<Long, ItemSolicitacao> itensPorId = itens.stream()
                .collect(Collectors.toMap(ItemSolicitacao::getId, Function.identity()));
        List<ReservaKitItem> reservasAtivas = reservaKitRepository.findAtivasBySolicitacaoId(sol.getId());
        Map<Long, BigDecimal> jaReservadoPorItem = reservasAtivas.stream()
                .collect(Collectors.groupingBy(
                        r -> r.getItemSolicitacao().getId(),
                        Collectors.reducing(BigDecimal.ZERO, ReservaKitItem::getQuantidadeReservada, BigDecimal::add)));

        LocalDateTime agora = LocalDateTime.now();
        List<ReservarKitRequest.ItemReservaRequest> reservasOrdenadas = request.reservas().stream()
                .sorted(Comparator.comparing(ReservarKitRequest.ItemReservaRequest::loteId)
                        .thenComparing(ReservarKitRequest.ItemReservaRequest::itemSolicitacaoId))
                .toList();
        for (ReservarKitRequest.ItemReservaRequest resReq : reservasOrdenadas) {
            ItemSolicitacao item = itensPorId.get(resReq.itemSolicitacaoId());
            if (item == null) {
                throw new SfarDomainException("Item " + resReq.itemSolicitacaoId() + " não pertence a este kit.");
            }
            BigDecimal jaReservado = jaReservadoPorItem.getOrDefault(item.getId(), BigDecimal.ZERO);
            BigDecimal limiteDisponivelParaReserva = item.getQuantidadeRestante().subtract(jaReservado);
            if (resReq.quantidadeReservada().compareTo(limiteDisponivelParaReserva) > 0) {
                BigDecimal limExib = limiteDisponivelParaReserva.compareTo(BigDecimal.ZERO) > 0
                        ? limiteDisponivelParaReserva : BigDecimal.ZERO;
                throw new SfarDomainException(
                        "A quantidade reservada de " + item.getProduto().getNome()
                                + " excede o restante ainda não reservado ("
                                + limExib.stripTrailingZeros().toPlainString() + ").");
            }
            Lote loteReservado = estoqueService.reservarParaKit(
                    resReq.loteId(),
                    resReq.quantidadeReservada(),
                    farmaceutico,
                    "Reserva para kit cirúrgico " + sol.getNumeroProtocolo(),
                    null,
                    sol.getId());
            ReservaKitItem reserva = ReservaKitItem.criar(
                    item, loteReservado, farmaceutico, resReq.quantidadeReservada(), agora);
            reservaKitRepository.save(reserva);
            jaReservadoPorItem.put(item.getId(), jaReservado.add(resReq.quantidadeReservada()));
        }

        if (sol.getStatus() == StatusSolicitacao.ABERTA) {
            sol.iniciarAnalise(farmaceutico, null, agora);
        }
        sol.registrarEvento(
                farmaceutico,
                sol.getStatus(),
                sol.getStatus(),
                "Materiais reservados em estoque para montagem do kit cirúrgico.",
                agora);
        Solicitacao salva = solicitacaoRepository.save(sol);
        return montarDetalhe(salva, true);
    }

    @Transactional
    public SolicitacaoDetalheResponse liberarReservasKit(Long id, String farmaceuticoUserId) {
        Farmaceutico farmaceutico = buscarFarmaceuticoLogado(farmaceuticoUserId);
        Solicitacao sol = solicitacaoRepository.findByIdWithLock(id)
                .orElseThrow(() -> new IdNotFoundException(id, "Solicitação"));
        boolean houve = liberarReservasAtivas(
                sol,
                farmaceutico,
                "Liberação manual de reserva do kit " + sol.getNumeroProtocolo(),
                null);
        if (!houve) {
            throw new SfarDomainException("Este kit não possui reservas ativas para liberar.");
        }
        LocalDateTime agora = LocalDateTime.now();
        sol.registrarEvento(
                farmaceutico,
                sol.getStatus(),
                sol.getStatus(),
                "Reservas de estoque do kit cirúrgico liberadas e devolvidas ao saldo disponível.",
                agora);
        Solicitacao salva = solicitacaoRepository.save(sol);
        return montarDetalhe(salva, true);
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
        if (sol.isContingencia()) {
            throw new SfarDomainException(
                    "Solicitações em contingência são registradas como concluídas e não passam por disponibilização de retirada.");
        }
        if (sol.getStatus() == StatusSolicitacao.ABERTA) {
            throw new SfarDomainException(
                    "Clique em Iniciar Análise antes de dispensar e disponibilizar para retirada.");
        }
        if (sol.getStatus().isAguardandoRetirada()) {
            throw new SfarDomainException(
                    "Esta solicitação já foi disponibilizada para retirada e não permite nova dispensação.");
        }
        if (sol.getStatus() != StatusSolicitacao.EM_ANALISE || sol.getEntregueEm() != null) {
            throw new SfarDomainException(
                    "A solicitação não pode ser dispensada no status atual (" + sol.getStatus() + ").");
        }
        if (sol.getCategoria() == CategoriaSolicitacao.KIT_CIRURGICO && sol.isUrgenciaKit() && !sol.isUrgenciaKitAutorizada()) {
            sol.autorizarUrgenciaKit(farmaceutico, "Autorizada automaticamente ao dispensar o kit.", LocalDateTime.now());
        }

        List<ItemSolicitacao> itens = itemRepository.findAllBySolicitacaoIdWithProduto(sol.getId());
        Map<Long, ItemSolicitacao> itensPorId = itens.stream()
                .collect(Collectors.toMap(ItemSolicitacao::getId, Function.identity()));
        List<ReservaKitItem> reservasAtivas = reservaKitRepository.findAtivasBySolicitacaoId(sol.getId());

        LocalDateTime agora = LocalDateTime.now();
        List<DispensarItemRequest> dispensacoesOrdenadas = request.dispensacoes().stream()
                .sorted(Comparator.comparing(DispensarItemRequest::loteId)
                        .thenComparing(DispensarItemRequest::itemSolicitacaoId))
                .toList();
        for (DispensarItemRequest dispReq : dispensacoesOrdenadas) {
            ItemSolicitacao item = itensPorId.get(dispReq.itemSolicitacaoId());
            if (item == null) {
                throw new SfarDomainException(
                        "Item " + dispReq.itemSolicitacaoId() + " não pertence à solicitação " + sol.getNumeroProtocolo() + ".");
            }

            // Consome primeiro eventual reserva ativa para o mesmo (item, lote) evitando baixa duplicada
            BigDecimal restanteParaDebitar = dispReq.quantidadeDispensada();
            BigDecimal cobertoPorReserva = BigDecimal.ZERO;
            for (ReservaKitItem reserva : reservasAtivas) {
                if (!reserva.isAtiva() || restanteParaDebitar.compareTo(BigDecimal.ZERO) == 0) {
                    continue;
                }
                if (reserva.getItemSolicitacao().getId().equals(item.getId())
                        && reserva.getLote().getId().equals(dispReq.loteId())) {
                    BigDecimal usar = restanteParaDebitar.min(reserva.getQuantidadeReservada());
                    cobertoPorReserva = cobertoPorReserva.add(usar);
                    restanteParaDebitar = restanteParaDebitar.subtract(usar);
                    if (usar.compareTo(reserva.getQuantidadeReservada()) == 0) {
                        reserva.encerrar(agora);
                    } else {
                        reserva.setQuantidadeReservada(reserva.getQuantidadeReservada().subtract(usar));
                    }
                    reservaKitRepository.save(reserva);
                }
            }

            String obsReceituario = dispReq.numeroReceituario() != null && !dispReq.numeroReceituario().isBlank()
                    ? "Receituário: " + dispReq.numeroReceituario().trim()
                    : null;

            Lote loteFinal = null;
            if (cobertoPorReserva.compareTo(BigDecimal.ZERO) > 0) {
                loteFinal = estoqueService.registrarConversaoReservaEmDispensacao(
                        dispReq.loteId(),
                        cobertoPorReserva,
                        farmaceutico,
                        "Dispensação de item reservado do kit " + sol.getNumeroProtocolo(),
                        obsReceituario,
                        sol.getId());
            }
            if (restanteParaDebitar.compareTo(BigDecimal.ZERO) > 0) {
                loteFinal = estoqueService.debitarParaDispensacao(
                        dispReq.loteId(),
                        restanteParaDebitar,
                        farmaceutico,
                        "Dispensação da solicitação " + sol.getNumeroProtocolo(),
                        obsReceituario,
                        sol.getId());
            }

            DispensacaoItem dispensacao = DispensacaoItem.criar(
                    item,
                    loteFinal,
                    farmaceutico,
                    dispReq.quantidadeDispensada(),
                    dispReq.numeroReceituario(),
                    agora);
            item.registrarDispensacao(dispensacao);
            itemRepository.save(item);
        }

        // Libera imediatamente qualquer excesso de reserva por item (ex.: reservou no Lote A e dispensou pelo Lote B),
        // garantindo a invariante: reservasAtivas(item) <= item.getQuantidadeRestante()
        liberarExcessoReservasPorItem(
                sol,
                itens,
                reservasAtivas,
                farmaceutico,
                "Liberação automática de sobra de reserva após dispensação de " + sol.getNumeroProtocolo(),
                agora);

        LocalDateTime limiteRetirada = prazoUtilCalculator.calcularPrazoRetirada(agora);
        sol.registrarDispensacaoELiberarRetirada(
                farmaceutico,
                request.observacoesFarmaceutico(),
                limiteRetirada,
                agora);
        Solicitacao salva = solicitacaoRepository.save(sol);
        notificacaoService.notificarUsuario(
                salva.getMedico(),
                "Solicitação liberada para retirada: " + salva.getNumeroProtocolo(),
                "Os materiais da solicitação " + salva.getNumeroProtocolo()
                        + " foram dispensados pela farmácia e estão disponíveis para retirada.",
                TipoReferenciaNotificacao.SOLICITACAO,
                salva.getId());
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
        notificacaoService.notificarUsuario(
                salva.getMedico(),
                "Prazo de retirada prorrogado: " + salva.getNumeroProtocolo(),
                "A farmácia prorrogou o prazo de retirada da solicitação " + salva.getNumeroProtocolo()
                        + " por mais 4 dias úteis.",
                TipoReferenciaNotificacao.SOLICITACAO,
                salva.getId());
        return montarDetalhe(salva, true);
    }

    @Transactional
    public SolicitacaoDetalheResponse prorrogarDevolucaoKit(
            Long id,
            ProrrogarDevolucaoKitRequest request,
            String farmaceuticoUserId) {
        Farmaceutico farmaceutico = buscarFarmaceuticoLogado(farmaceuticoUserId);
        Solicitacao sol = solicitacaoRepository.findByIdWithLock(id)
                .orElseThrow(() -> new IdNotFoundException(id, "Solicitação"));
        LocalDateTime agora = LocalDateTime.now();
        LocalDateTime base = (sol.getDataLimiteDevolucaoKit() != null && sol.getDataLimiteDevolucaoKit().isAfter(agora))
                ? sol.getDataLimiteDevolucaoKit()
                : agora;
        int diasExcepcionais = expedientePolicy.obterParametros().diasUteisDevolucaoKit();
        LocalDateTime novoLimite = prazoUtilCalculator.calcularPrazoDevolucaoExcepcionalKit(base);
        sol.prorrogarDevolucaoKit(farmaceutico, novoLimite, request.justificativa(), agora);
        Solicitacao salva = solicitacaoRepository.save(sol);
        notificacaoService.notificarUsuario(
                salva.getMedico(),
                "Prazo de devolução do kit estendido: " + salva.getNumeroProtocolo(),
                "A farmácia concedeu prazo excepcional (+" + diasExcepcionais + " dias úteis) para devolução do kit "
                        + salva.getNumeroProtocolo() + ".",
                TipoReferenciaNotificacao.DEVOLUCAO_KIT,
                salva.getId());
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
        LocalDateTime agora = LocalDateTime.now();
        if (sol.getCategoria() == CategoriaSolicitacao.KIT_CIRURGICO) {
            liberarReservasAtivas(
                    sol,
                    farmaceutico,
                    "Liberação automática de reserva remanescente na entrega do kit " + sol.getNumeroProtocolo(),
                    null);
        }
        LocalDateTime limiteDevolucaoKit = calcularLimiteInicialDevolucaoKit(sol, agora);
        sol.confirmarEntrega(farmaceutico, obs, agora, limiteDevolucaoKit);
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
        LocalDateTime agora = LocalDateTime.now();
        if (sol.getCategoria() == CategoriaSolicitacao.KIT_CIRURGICO) {
            liberarReservasAtivas(
                    sol,
                    sol.getFarmaceutico() != null ? sol.getFarmaceutico() : medico,
                    "Liberação automática de reserva remanescente no recebimento do kit " + sol.getNumeroProtocolo(),
                    null);
        }
        LocalDateTime limiteDevolucaoKit = calcularLimiteInicialDevolucaoKit(sol, agora);
        sol.confirmarRecebimento(medico, obs, agora, limiteDevolucaoKit);
        Solicitacao salva = solicitacaoRepository.save(sol);
        return montarDetalhe(salva, false);
    }

    @Transactional
    public SolicitacaoDetalheResponse registrarDevolucaoPeloMedico(
            Long id,
            RegistrarDevolucaoMedicoRequest request,
            String medicoUserId) {
        Medico medico = buscarMedicoLogado(medicoUserId);
        Solicitacao sol = solicitacaoRepository.findByIdWithLock(id)
                .orElseThrow(() -> new IdNotFoundException(id, "Solicitação"));
        if (sol.getMedico().getId() != medico.getId()) {
            throw new ForbiddenOperationException("Você não pode registrar devolução de uma solicitação de outro médico.");
        }

        List<ItemSolicitacao> itens = itemRepository.findAllBySolicitacaoIdWithProduto(sol.getId());
        Map<Long, ItemSolicitacao> itensPorId = itens.stream()
                .collect(Collectors.toMap(ItemSolicitacao::getId, Function.identity()));
        List<DispensacaoItem> dispensacoes = dispensacaoRepository.findAllBySolicitacaoIdWithDetalhes(sol.getId())
                .stream().filter(d -> !d.isEstornada()).toList();
        Map<String, BigDecimal> jaConferidoPorItemELote = mapearJaConferidoPorItemELote(sol.getId());
        Map<String, BigDecimal> dispensadoPorItemELote = new HashMap<>();
        for (DispensacaoItem d : dispensacoes) {
            String key = d.getItemSolicitacao().getId() + "|" + d.getLote().getId();
            dispensadoPorItemELote.merge(key, d.getQuantidadeDispensada(), BigDecimal::add);
        }
        for (Map.Entry<String, BigDecimal> entry : jaConferidoPorItemELote.entrySet()) {
            dispensadoPorItemELote.computeIfPresent(entry.getKey(), (k, v) -> {
                BigDecimal diff = v.subtract(entry.getValue());
                return diff.compareTo(BigDecimal.ZERO) > 0 ? diff : BigDecimal.ZERO;
            });
        }

        LocalDateTime agora = LocalDateTime.now();
        List<RegistrarDevolucaoMedicoRequest.ItemDevolucaoMedicoRequest> itensReq = request.itens() != null
                ? request.itens()
                : Collections.emptyList();

        if (sol.getCategoria() != CategoriaSolicitacao.KIT_CIRURGICO && itensReq.isEmpty()) {
            throw new SfarDomainException("Informe ao menos um item com quantidade para registrar a devolução.");
        }

        Map<String, BigDecimal> informadoAcumulado = new HashMap<>();
        for (var itemReq : itensReq) {
            ItemSolicitacao item = itensPorId.get(itemReq.itemSolicitacaoId());
            if (item == null) {
                throw new SfarDomainException("Item " + itemReq.itemSolicitacaoId() + " não pertence a esta solicitação.");
            }
            String key = item.getId() + "|" + itemReq.loteId();
            BigDecimal disponivelParaDevolucao = dispensadoPorItemELote.getOrDefault(key, BigDecimal.ZERO);
            BigDecimal totalInformado = informadoAcumulado.getOrDefault(key, BigDecimal.ZERO).add(itemReq.quantidadeInformada());
            if (disponivelParaDevolucao.compareTo(BigDecimal.ZERO) <= 0) {
                throw new SfarDomainException(
                        "Não há saldo restante elegível para devolução do item " + item.getProduto().getNome() + " neste lote.");
            }
            if (totalInformado.compareTo(disponivelParaDevolucao) > 0) {
                throw new SfarDomainException(
                        "A quantidade informada para devolução de " + item.getProduto().getNome()
                                + " excede o saldo restante elegível neste lote ("
                                + disponivelParaDevolucao.stripTrailingZeros().toPlainString() + ").");
            }
            Lote lote = loteRepository.findById(itemReq.loteId())
                    .orElseThrow(() -> new IdNotFoundException(itemReq.loteId(), "Lote"));
            devolucaoMedicoRepository.save(DevolucaoItemMedico.criar(
                    sol, item, lote, itemReq.quantidadeInformada(), itemReq.observacao(), agora));
            informadoAcumulado.put(key, totalInformado);
        }

        sol.registrarDevolucaoPeloMedico(
                medico,
                request.tipoDevolucao(),
                request.motivoDevolucao(),
                request.observacoesDevolucao(),
                agora);
        Solicitacao salva = solicitacaoRepository.save(sol);
        notificacaoService.notificarFarmaceuticos(
                "Devolução aguardando conferência: " + salva.getNumeroProtocolo(),
                "O(a) médico(a) " + medico.getNome() + " registrou devolução para a solicitação "
                        + salva.getNumeroProtocolo() + ".",
                TipoReferenciaNotificacao.DEVOLUCAO_KIT,
                salva.getId(),
                false);
        return montarDetalhe(salva, false);
    }

    @Transactional
    public SolicitacaoDetalheResponse conferirDevolucao(
            Long id,
            ConferirDevolucaoRequest request,
            String farmaceuticoUserId) {
        Farmaceutico farmaceutico = buscarFarmaceuticoLogado(farmaceuticoUserId);
        Solicitacao sol = solicitacaoRepository.findByIdWithLock(id)
                .orElseThrow(() -> new IdNotFoundException(id, "Solicitação"));
        if (sol.getStatus() != StatusSolicitacao.CONFERENCIA_KIT && sol.getStatus() != StatusSolicitacao.AGUARDANDO_DEVOLUCAO_KIT) {
            throw new SfarDomainException("Esta solicitação não está aguardando conferência de devolução.");
        }

        List<ItemSolicitacao> itens = itemRepository.findAllBySolicitacaoIdWithProduto(sol.getId());
        Map<Long, ItemSolicitacao> itensPorId = itens.stream()
                .collect(Collectors.toMap(ItemSolicitacao::getId, Function.identity()));
        List<DispensacaoItem> dispensacoes = dispensacaoRepository.findAllBySolicitacaoIdWithDetalhes(sol.getId())
                .stream().filter(d -> !d.isEstornada()).toList();
        Map<String, BigDecimal> jaConferidoPorItemELote = mapearJaConferidoPorItemELote(sol.getId());
        Map<String, BigDecimal> dispensadoPorItemELote = new HashMap<>();
        for (DispensacaoItem d : dispensacoes) {
            String key = d.getItemSolicitacao().getId() + "|" + d.getLote().getId();
            dispensadoPorItemELote.merge(key, d.getQuantidadeDispensada(), BigDecimal::add);
        }
        for (Map.Entry<String, BigDecimal> entry : jaConferidoPorItemELote.entrySet()) {
            dispensadoPorItemELote.computeIfPresent(entry.getKey(), (k, v) -> {
                BigDecimal diff = v.subtract(entry.getValue());
                return diff.compareTo(BigDecimal.ZERO) > 0 ? diff : BigDecimal.ZERO;
            });
        }

        LocalDateTime agora = LocalDateTime.now();
        boolean regularizadoNoPrazo = sol.getDataLimiteDevolucaoKit() == null
                || !agora.isAfter(sol.getDataLimiteDevolucaoKit());

        Map<String, BigDecimal> conferidoPorItemELote = new HashMap<>();
        List<ConferirDevolucaoRequest.ItemConferenciaRequest> itensOrdenados = request.itens().stream()
                .sorted(Comparator.comparing(ConferirDevolucaoRequest.ItemConferenciaRequest::loteId)
                        .thenComparing(ConferirDevolucaoRequest.ItemConferenciaRequest::itemSolicitacaoId))
                .toList();
        for (var confReq : itensOrdenados) {
            ItemSolicitacao item = itensPorId.get(confReq.itemSolicitacaoId());
            if (item == null) {
                throw new SfarDomainException("Item " + confReq.itemSolicitacaoId() + " não pertence a esta solicitação.");
            }
            String key = item.getId() + "|" + confReq.loteId();
            BigDecimal saldoParaConferir = dispensadoPorItemELote.getOrDefault(key, BigDecimal.ZERO);
            BigDecimal totalConferido = conferidoPorItemELote.getOrDefault(key, BigDecimal.ZERO).add(confReq.quantidade());
            if (saldoParaConferir.compareTo(BigDecimal.ZERO) <= 0) {
                throw new SfarDomainException(
                        "Não há saldo restante pendente de conferência para " + item.getProduto().getNome() + " neste lote.");
            }
            if (totalConferido.compareTo(saldoParaConferir) > 0) {
                throw new SfarDomainException(
                        "A soma das destinações de " + item.getProduto().getNome()
                                + " excede o saldo pendente de conferência no lote ("
                                + saldoParaConferir.stripTrailingZeros().toPlainString() + ").");
            }

            Lote lote = loteRepository.findById(confReq.loteId())
                    .orElseThrow(() -> new IdNotFoundException(confReq.loteId(), "Lote"));
            boolean reintegrado = false;
            if (confReq.destinacao() == DestinacaoItem.RETORNO_ESTOQUE) {
                if (lote.getDataValidade().isBefore(LocalDate.now())) {
                    throw new SfarDomainException(
                            "O lote " + lote.getNumeroLote() + " está vencido (" + lote.getDataValidade()
                                    + ") e não pode ser reintegrado ao estoque; utilize Descarte por Validade.");
                }
                lote = estoqueService.reintegrarDevolucao(
                        confReq.loteId(),
                        confReq.quantidade(),
                        farmaceutico,
                        "Reintegração por devolução da solicitação " + sol.getNumeroProtocolo(),
                        confReq.observacao(),
                        sol.getId());
                item.registrarDevolucaoReintegrada(confReq.quantidade());
                reintegrado = true;
            } else if (confReq.destinacao().representaDescarteOuPerda()) {
                lote = estoqueService.registrarAuditoriaDescarteDevolucao(
                        confReq.loteId(),
                        confReq.quantidade(),
                        farmaceutico,
                        "Conferência de devolução (" + confReq.destinacao() + ") — " + sol.getNumeroProtocolo(),
                        confReq.justificativa(),
                        sol.getId());
                item.registrarDescarteOuPerda(confReq.quantidade());
            }

            ConferenciaDevolucaoItem conferencia = ConferenciaDevolucaoItem.criar(
                    item,
                    lote,
                    farmaceutico,
                    confReq.destinacao(),
                    confReq.quantidade(),
                    confReq.numeroReceituario(),
                    confReq.justificativa(),
                    reintegrado,
                    regularizadoNoPrazo,
                    confReq.observacao(),
                    agora);
            conferenciaRepository.save(conferencia);
            itemRepository.save(item);
            conferidoPorItemELote.put(key, totalConferido);
        }

        // Para Kit Cirúrgico, exige destinação integral de 100% do saldo dispensado pendente antes de concluir
        if (sol.getCategoria() == CategoriaSolicitacao.KIT_CIRURGICO) {
            for (Map.Entry<String, BigDecimal> entry : dispensadoPorItemELote.entrySet()) {
                BigDecimal pendente = entry.getValue();
                if (pendente.compareTo(BigDecimal.ZERO) <= 0) {
                    continue;
                }
                BigDecimal conferidoAgora = conferidoPorItemELote.getOrDefault(entry.getKey(), BigDecimal.ZERO);
                if (conferidoAgora.compareTo(pendente) < 0) {
                    throw new SfarDomainException(
                            "Para concluir a conferência do kit cirúrgico, informe a destinação integral de todos os itens dispensados pendentes.");
                }
            }
        }

        // Marca todos os registros declarados pelo médico como conferidos
        for (DevolucaoItemMedico dev : devolucaoMedicoRepository.findAllBySolicitacaoIdWithDetalhes(sol.getId())) {
            if (!dev.isConferido()) {
                dev.setConferido(true);
                devolucaoMedicoRepository.save(dev);
            }
        }

        sol.concluirConferenciaDevolucao(farmaceutico, request.observacoesFarmaceutico(), regularizadoNoPrazo, agora);
        Solicitacao salva = solicitacaoRepository.save(sol);
        notificacaoService.notificarUsuario(
                salva.getMedico(),
                "Conferência de devolução concluída: " + salva.getNumeroProtocolo(),
                "A farmácia concluiu a conferência da devolução do protocolo " + salva.getNumeroProtocolo() + ".",
                TipoReferenciaNotificacao.DEVOLUCAO_KIT,
                salva.getId());
        return montarDetalhe(salva, true);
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
        liberarReservasAtivas(
                sol,
                medico,
                "Liberação automática de reserva por cancelamento pelo médico (" + sol.getNumeroProtocolo() + ")",
                request.motivo());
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

        boolean liberouReserva = liberarReservasAtivas(
                sol,
                farmaceutico,
                "Liberação de reserva por cancelamento de " + sol.getNumeroProtocolo(),
                request.motivo());
        boolean houveEstorno = estornarDispensacoesAtivas(
                sol,
                farmaceutico,
                "Estorno por cancelamento da solicitação " + sol.getNumeroProtocolo(),
                request.motivo());

        sol.cancelarPeloFarmaceutico(farmaceutico, request.motivo(), houveEstorno || liberouReserva, LocalDateTime.now());
        Solicitacao salva = solicitacaoRepository.save(sol);
        notificacaoService.notificarUsuario(
                salva.getMedico(),
                "Solicitação cancelada pela farmácia: " + salva.getNumeroProtocolo(),
                "Sua solicitação " + salva.getNumeroProtocolo() + " foi cancelada. Motivo: " + request.motivo().trim(),
                TipoReferenciaNotificacao.SOLICITACAO,
                salva.getId());
        return montarDetalhe(salva, true);
    }

    @Transactional
    public int processarVencidasNaoRetiradas() {
        LocalDateTime agora = LocalDateTime.now();
        List<Solicitacao> vencidas = solicitacaoRepository.findSolicitacoesVencidasParaRetirada(agora);
        int processadas = 0;
        for (Solicitacao sol : vencidas) {
            Usuario responsavel = sol.getFarmaceutico() != null ? sol.getFarmaceutico() : sol.getMedico();
            liberarReservasAtivas(
                    sol,
                    responsavel,
                    "Liberação automática de reserva por vencimento da solicitação " + sol.getNumeroProtocolo(),
                    "Prazo limite de retirada vencido.");
            estornarDispensacoesAtivas(
                    sol,
                    responsavel,
                    "Estorno automático por não retirada da solicitação " + sol.getNumeroProtocolo(),
                    "Prazo limite de retirada vencido.");
            sol.marcarVencidaNaoRetirada(responsavel, agora);
            solicitacaoRepository.save(sol);
            notificacaoService.notificarUsuario(
                    sol.getMedico(),
                    "Solicitação cancelada por prazo expirado: " + sol.getNumeroProtocolo(),
                    "O prazo de retirada da solicitação " + sol.getNumeroProtocolo()
                            + " expirou e os itens retornaram ao estoque.",
                    TipoReferenciaNotificacao.SOLICITACAO,
                    sol.getId());
            processadas++;
        }
        if (processadas > 0) {
            log.info("Rotina SFAR: {} solicitação(ões) canceladas por não retirada com estorno ao estoque.", processadas);
        }
        return processadas;
    }

    @Transactional
    public int processarAlertasKitsAtrasados() {
        LocalDateTime agora = LocalDateTime.now();
        List<Solicitacao> atrasados = solicitacaoRepository.findKitsAtrasadosGlobal(agora);
        for (Solicitacao kit : atrasados) {
            notificacaoService.notificarUsuario(
                    kit.getMedico(),
                    "Devolução de kit cirúrgico em atraso: " + kit.getNumeroProtocolo(),
                    "O prazo de devolução do kit " + kit.getNumeroProtocolo()
                            + " foi ultrapassado. Novos kits permanecem suspensos até a regularização junto à farmácia.",
                    TipoReferenciaNotificacao.DEVOLUCAO_KIT,
                    kit.getId(),
                    true);
            notificacaoService.notificarFarmaceuticos(
                    "Kit cirúrgico em atraso: " + kit.getNumeroProtocolo(),
                    "O kit " + kit.getNumeroProtocolo() + " (Dr(a). " + kit.getMedico().getNome()
                            + ") encontra-se com devolução vencida.",
                    TipoReferenciaNotificacao.DEVOLUCAO_KIT,
                    kit.getId(),
                    true);
        }
        return atrasados.size();
    }

    @Transactional
    public int processarAlertasContingenciasVencidas() {
        // Contingências não geram suspensão nem bloqueio para médicos; mantido como no-op idempotente para compatibilidade das rotinas.
        return 0;
    }

    private Map<String, BigDecimal> mapearJaConferidoPorItemELote(Long solicitacaoId) {
        Map<String, BigDecimal> mapa = new HashMap<>();
        for (ConferenciaDevolucaoItem conf : conferenciaRepository.findAllBySolicitacaoIdWithDetalhes(solicitacaoId)) {
            String key = conf.getItemSolicitacao().getId() + "|" + conf.getLote().getId();
            mapa.merge(key, conf.getQuantidade(), BigDecimal::add);
        }
        return mapa;
    }

    private LocalDateTime calcularLimiteInicialDevolucaoKit(Solicitacao sol, LocalDateTime agora) {
        if (sol.getCategoria() != CategoriaSolicitacao.KIT_CIRURGICO || sol.getDataLimiteDevolucaoKit() != null) {
            return sol.getDataLimiteDevolucaoKit();
        }
        LocalDateTime referencia = (sol.getDataProcedimento() != null && sol.getDataProcedimento().isAfter(agora))
                ? sol.getDataProcedimento()
                : agora;
        var fimTarde = expedientePolicy.obterParametros().fimTarde();
        LocalDate dataRef = referencia.toLocalDate();
        if (!expedientePolicy.isDiaUtil(dataRef) || referencia.toLocalTime().isAfter(fimTarde)) {
            return expedientePolicy.proximoDiaUtil(dataRef).atTime(fimTarde);
        }
        return dataRef.atTime(fimTarde);
    }

    private void liberarExcessoReservasPorItem(
            Solicitacao sol,
            List<ItemSolicitacao> itens,
            List<ReservaKitItem> reservasAtivas,
            Usuario responsavel,
            String motivo,
            LocalDateTime agora) {
        if (reservasAtivas == null || reservasAtivas.isEmpty()) {
            return;
        }
        Map<Long, List<ReservaKitItem>> reservasPorItem = new HashMap<>();
        for (ReservaKitItem r : reservasAtivas) {
            if (r.isAtiva() && r.getQuantidadeReservada().compareTo(BigDecimal.ZERO) > 0) {
                reservasPorItem
                        .computeIfAbsent(r.getItemSolicitacao().getId(), k -> new ArrayList<>())
                        .add(r);
            }
        }
        List<ReservaKitItem> paraLiberar = new ArrayList<>();
        Map<ReservaKitItem, BigDecimal> qtdPorReserva = new java.util.IdentityHashMap<>();
        for (ItemSolicitacao item : itens) {
            List<ReservaKitItem> lista = reservasPorItem.get(item.getId());
            if (lista == null || lista.isEmpty()) {
                continue;
            }
            BigDecimal totalReservado = lista.stream()
                    .map(ReservaKitItem::getQuantidadeReservada)
                    .reduce(BigDecimal.ZERO, BigDecimal::add);
            BigDecimal excesso = totalReservado.subtract(item.getQuantidadeRestante());
            if (excesso.compareTo(BigDecimal.ZERO) <= 0) {
                continue;
            }
            lista.sort(Comparator.comparing(r -> r.getLote().getId()));
            for (ReservaKitItem r : lista) {
                if (excesso.compareTo(BigDecimal.ZERO) <= 0) {
                    break;
                }
                BigDecimal liberar = excesso.min(r.getQuantidadeReservada());
                paraLiberar.add(r);
                qtdPorReserva.put(r, liberar);
                excesso = excesso.subtract(liberar);
            }
        }
        // Adquire locks de lote em ordem determinística (lote.id ASC) para evitar deadlock
        paraLiberar.sort(Comparator.comparing(r -> r.getLote().getId()));
        for (ReservaKitItem r : paraLiberar) {
            BigDecimal liberar = qtdPorReserva.get(r);
            estoqueService.liberarReservaKit(
                    r.getLote().getId(),
                    liberar,
                    responsavel,
                    motivo,
                    null,
                    sol.getId());
            if (liberar.compareTo(r.getQuantidadeReservada()) == 0) {
                r.encerrar(agora);
            } else {
                r.setQuantidadeReservada(r.getQuantidadeReservada().subtract(liberar));
            }
            reservaKitRepository.save(r);
        }
    }

    private boolean liberarReservasAtivas(
            Solicitacao sol,
            Usuario responsavel,
            String motivo,
            String observacao) {
        List<ReservaKitItem> ativas = reservaKitRepository.findAtivasBySolicitacaoId(sol.getId());
        if (ativas.isEmpty()) {
            return false;
        }
        ativas = ativas.stream()
                .sorted(Comparator.comparing(r -> r.getLote().getId()))
                .toList();
        LocalDateTime agora = LocalDateTime.now();
        for (ReservaKitItem r : ativas) {
            estoqueService.liberarReservaKit(
                    r.getLote().getId(),
                    r.getQuantidadeReservada(),
                    responsavel,
                    motivo,
                    observacao,
                    sol.getId());
            r.encerrar(agora);
            reservaKitRepository.save(r);
        }
        return true;
    }

    private boolean estornarDispensacoesAtivas(
            Solicitacao sol,
            Usuario responsavel,
            String motivo,
            String observacao) {
        List<DispensacaoItem> dispensacoes = dispensacaoRepository.findAllBySolicitacaoIdWithDetalhes(sol.getId()).stream()
                .filter(d -> !d.isEstornada())
                .sorted(Comparator.comparing(d -> d.getLote().getId()))
                .toList();
        boolean houveEstorno = false;
        Set<ItemSolicitacao> itensAfetados = new HashSet<>();

        for (DispensacaoItem disp : dispensacoes) {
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

    private Animal resolverAnimal(Long animalId) {
        if (animalId == null) {
            return null;
        }
        return animalLookupPort.buscarEntidadePorId(animalId)
                .orElseThrow(() -> new IdNotFoundException(animalId, "Animal"));
    }

    private void aplicarPacienteAvulso(Solicitacao sol, String textoLivre, PacienteAvulsoDados dados) {
        if (sol.getAnimal() != null) {
            sol.definirPacienteAvulsoDados(null, null);
            return;
        }
        if (dados != null && !dados.isVazio()) {
            PacienteAvulsoDados norm = dados.normalizado();
            try {
                String json = objectMapper.writeValueAsString(norm);
                String resumo = (textoLivre != null && !textoLivre.isBlank())
                        ? textoLivre.trim()
                        : norm.gerarResumoTexto();
                sol.definirPacienteAvulsoDados(json, resumo);
                return;
            } catch (Exception ex) {
                log.warn("Falha ao serializar dados estruturados do paciente avulso: {}", ex.getMessage());
            }
        }
        sol.definirPacienteAvulso(textoLivre);
    }

    private enum PoliticaControleEspecial {
        APENAS_NORMAIS,
        APENAS_CONTROLADOS,
        AMBOS
    }

    private Map<Long, Produto> validarECarregarProdutos(
            List<ItemSolicitacaoCreateRequest> itens,
            PoliticaControleEspecial politica) {
        Set<Long> produtosUnicos = new HashSet<>();
        Map<Long, Produto> produtosPorId = new HashMap<>();
        for (ItemSolicitacaoCreateRequest itemReq : itens) {
            if (!produtosUnicos.add(itemReq.produtoId())) {
                throw new SfarDomainException("Não inclua o mesmo produto mais de uma vez na mesma solicitação.");
            }
            Produto produto = produtoRepository.findById(itemReq.produtoId())
                    .orElseThrow(() -> new IdNotFoundException(itemReq.produtoId(), "Produto"));
            if (!produto.isAtivo()) {
                throw new SfarDomainException("O produto " + produto.getNome() + " está inativo no catálogo.");
            }
            if (politica == PoliticaControleEspecial.APENAS_CONTROLADOS && !produto.isControleEspecial()) {
                throw new SfarDomainException(
                        "O produto " + produto.getNome() + " não é um medicamento de controle especial.");
            }
            if (politica == PoliticaControleEspecial.APENAS_NORMAIS && produto.isControleEspecial()) {
                throw new SfarDomainException(
                        "O produto " + produto.getNome()
                                + " é um medicamento controlado e deve ser solicitado exclusivamente em uma Solicitação de Controlados.");
            }
            produtosPorId.put(produto.getId(), produto);
        }
        return produtosPorId;
    }

    private boolean verificarAlertaReserva(
            Long medicoId,
            List<ItemSolicitacaoCreateRequest> itens,
            Set<Long> produtoIds,
            LocalDateTime agora) {
        Map<Long, Double> mediasHistoricas = consultarMediasHistoricas(
                medicoId, produtoIds, agora.minusDays(JANELA_MEDIA_HISTORICA_DIAS), null);
        return itens.stream().anyMatch(itemReq -> mapper.isAcimaMediaHistorica(
                itemReq.quantidadeSolicitada(), mediasHistoricas.get(itemReq.produtoId())));
    }

    private void adicionarItens(
            Solicitacao sol,
            List<ItemSolicitacaoCreateRequest> itensReq,
            Map<Long, Produto> produtosPorId) {
        for (ItemSolicitacaoCreateRequest itemReq : itensReq) {
            Produto produto = produtosPorId.get(itemReq.produtoId());
            sol.adicionarItem(ItemSolicitacao.criar(produto, itemReq.quantidadeSolicitada(), itemReq.observacao()));
        }
    }

    private List<SolicitacaoResumoResponse> pesquisarSolicitacoes(
            String termo,
            Long medicoId,
            CategoriaSolicitacao categoria,
            StatusSolicitacao status,
            String setor,
            LocalDate dataInicio,
            LocalDate dataFim,
            boolean somenteContingencia,
            boolean somenteDevolucoes) {
        if (dataInicio != null && dataFim != null && dataInicio.isAfter(dataFim)) {
            throw new SfarDomainException("A data inicial não pode ser posterior à data final.");
        }
        String pattern = (termo == null || termo.isBlank())
                ? ""
                : "%" + termo.trim().toLowerCase(Locale.ROOT) + "%";
        String setorNorm = (setor == null || setor.isBlank())
                ? ""
                : setor.trim().toLowerCase(Locale.ROOT);
        LocalDateTime inicio = dataInicio != null ? dataInicio.atStartOfDay() : null;
        LocalDateTime fim = dataFim != null ? dataFim.atTime(23, 59, 59) : null;
        return solicitacaoRepository.pesquisarResumo(
                pattern, medicoId, categoria, status, setorNorm, inicio, fim, somenteContingencia, somenteDevolucoes);
    }

    private SolicitacaoDetalheResponse montarDetalhe(Solicitacao sol, boolean visaoFarmaceutico) {
        Solicitacao carregada = solicitacaoRepository.findByIdWithDetalhes(sol.getId()).orElse(sol);
        List<ItemSolicitacao> itens = itemRepository.findAllBySolicitacaoIdWithProduto(carregada.getId());
        List<DispensacaoItem> dispensacoes = dispensacaoRepository.findAllBySolicitacaoIdWithDetalhes(carregada.getId());
        List<ReservaKitItem> reservas = reservaKitRepository.findAllBySolicitacaoIdWithDetalhes(carregada.getId());
        List<DevolucaoItemMedico> devolucoesInformadas = devolucaoMedicoRepository
                .findAllBySolicitacaoIdWithDetalhes(carregada.getId());
        List<ConferenciaDevolucaoItem> conferencias = conferenciaRepository
                .findAllBySolicitacaoIdWithDetalhes(carregada.getId());
        List<HistoricoSolicitacao> historico = historicoRepository.findAllBySolicitacaoIdWithUsuario(carregada.getId());

        Map<Long, BigDecimal> saldos = Collections.emptyMap();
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

        return mapper.toDetalheResponse(
                carregada, itens, dispensacoes, reservas, devolucoesInformadas, conferencias, historico,
                visaoFarmaceutico, saldos, medias);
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
        protocoloContadorRepository.garantirExistenciaAno(ano);
        ProtocoloContador contador = protocoloContadorRepository.findByAnoWithLock(ano)
                .orElseThrow(() -> new SfarDomainException("Não foi possível inicializar o contador de protocolos do ano " + ano + "."));
        String protocolo = contador.proximoProtocolo();
        protocoloContadorRepository.save(contador);
        return protocolo;
    }

    private Medico buscarMedicoLogado(String userId) {
        return medicoLookupPort.buscarEntidadePorUserId(userId)
                .orElseThrow(() -> new ResourceNotFoundException("Médico", "userId", userId));
    }

    private Farmaceutico buscarFarmaceuticoLogado(String userId) {
        Farmaceutico farmaceutico = farmaceuticoRepository.findByUserId(userId)
                .orElseThrow(() -> new ResourceNotFoundException("Farmacêutico", "userId", userId));
        if (!farmaceutico.isAtivo() || Boolean.TRUE.equals(farmaceutico.getDeleted())) {
            throw new ForbiddenOperationException("Sua conta de farmacêutico está inativa.");
        }
        return farmaceutico;
    }
}
