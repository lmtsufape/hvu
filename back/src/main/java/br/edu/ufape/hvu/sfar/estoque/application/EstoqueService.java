package br.edu.ufape.hvu.sfar.estoque.application;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.stream.Collectors;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import br.edu.ufape.hvu.sfar.shared.domain.SfarParametrosProvider;
import br.edu.ufape.hvu.sfar.shared.domain.SfarParametrosSnapshot;
import br.edu.ufape.hvu.exception.IdNotFoundException;
import br.edu.ufape.hvu.exception.ResourceNotFoundException;
import br.edu.ufape.hvu.exception.types.auth.ForbiddenOperationException;
import br.edu.ufape.hvu.model.Usuario;
import br.edu.ufape.hvu.sfar.estoque.domain.Lote;
import br.edu.ufape.hvu.sfar.estoque.domain.LoteRepository;
import br.edu.ufape.hvu.sfar.estoque.domain.MovimentacaoEstoque;
import br.edu.ufape.hvu.sfar.estoque.domain.MovimentacaoEstoqueRepository;
import br.edu.ufape.hvu.sfar.estoque.domain.SituacaoLote;
import br.edu.ufape.hvu.sfar.estoque.domain.TipoMovimentacao;
import br.edu.ufape.hvu.sfar.estoque.dto.AjusteInventarioRequest;
import br.edu.ufape.hvu.sfar.estoque.dto.AlterarSituacaoLoteRequest;
import br.edu.ufape.hvu.sfar.estoque.dto.AlterarValidadeLoteRequest;
import br.edu.ufape.hvu.sfar.estoque.dto.BaixaEspecialLoteRequest;
import br.edu.ufape.hvu.sfar.estoque.dto.IndicadoresEstoqueResponse;
import br.edu.ufape.hvu.sfar.estoque.dto.LoteDisponivelOptionResponse;
import br.edu.ufape.hvu.sfar.estoque.dto.LoteEstoqueResumoResponse;
import br.edu.ufape.hvu.sfar.estoque.dto.MovimentacaoResumoResponse;
import br.edu.ufape.hvu.sfar.estoque.dto.RegistrarEntradaAvulsaRequest;
import br.edu.ufape.hvu.sfar.farmaceutico.domain.Farmaceutico;
import br.edu.ufape.hvu.sfar.farmaceutico.domain.FarmaceuticoRepository;
import br.edu.ufape.hvu.sfar.notificacao.application.NotificacaoService;
import br.edu.ufape.hvu.sfar.notificacao.domain.TipoReferenciaNotificacao;
import br.edu.ufape.hvu.sfar.produto.domain.Produto;
import br.edu.ufape.hvu.sfar.produto.domain.ProdutoRepository;
import br.edu.ufape.hvu.sfar.shared.domain.SfarDomainException;
import lombok.RequiredArgsConstructor;

@Service
@RequiredArgsConstructor
public class EstoqueService {

    private static final Logger log = LoggerFactory.getLogger(EstoqueService.class);
    public static final int DIAS_ALERTA_VENCIMENTO = 60;
    public static final int DIAS_PADRAO_OCIOSIDADE = 90;

    private final LoteRepository loteRepository;
    private final MovimentacaoEstoqueRepository movimentacaoRepository;
    private final ProdutoRepository produtoRepository;
    private final FarmaceuticoRepository farmaceuticoRepository;
    private final EstoqueMapper mapper;
    private final NotificacaoService notificacaoService;

    private SfarParametrosProvider parametrosProvider = SfarParametrosProvider.padrao();

    @Autowired(required = false)
    public void setParametrosProvider(SfarParametrosProvider parametrosProvider) {
        if (parametrosProvider != null) {
            this.parametrosProvider = parametrosProvider;
        }
    }

    private SfarParametrosSnapshot obterParametros() {
        return parametrosProvider != null ? parametrosProvider.obterParametros() : SfarParametrosSnapshot.padrao();
    }

    @Transactional(readOnly = true)
    public List<LoteEstoqueResumoResponse> listarLotes(
            String termo,
            String categoria,
            SituacaoLote situacao,
            Boolean somenteEstoqueBaixo) {
        String termoPattern = (termo == null || termo.isBlank())
                ? ""
                : "%" + termo.trim().toLowerCase(Locale.ROOT) + "%";
        String categoriaNormalizada = (categoria == null || categoria.isBlank())
                ? ""
                : categoria.trim().toLowerCase(Locale.ROOT);

        List<Lote> lotes = loteRepository.pesquisarComDetalhes(termoPattern, categoriaNormalizada, situacao);
        LocalDate hoje = LocalDate.now();
        Map<Long, Integer> saldoPorProduto = mapearSaldoDisponivel(hoje);
        Map<Long, LocalDateTime> ultimaMovPorLote = mapearUltimaMovimentacao();

        return lotes.stream()
                .map(l -> mapper.toLoteEstoqueResumo(l, saldoPorProduto, ultimaMovPorLote))
                .filter(dto -> !Boolean.TRUE.equals(somenteEstoqueBaixo) || dto.abaixoDoMinimo())
                .toList();
    }

    @Transactional(readOnly = true)
    public List<LoteDisponivelOptionResponse> listarDisponiveisFefo(Long produtoId) {
        return loteRepository.listarDisponiveisFefo(produtoId, LocalDate.now());
    }

    @Transactional(readOnly = true)
    public List<LoteEstoqueResumoResponse> listarOciososOuInserviveis(Integer diasSemMovimentacao) {
        int diasPadrao = obterParametros().diasItemOcioso();
        int dias = (diasSemMovimentacao == null || diasSemMovimentacao <= 0)
                ? diasPadrao
                : diasSemMovimentacao;
        LocalDateTime corte = LocalDateTime.now().minusDays(dias);
        LocalDate hoje = LocalDate.now();

        List<Lote> lotes = loteRepository.findLotesOciososOuInserviveis(corte);
        Map<Long, Integer> saldoPorProduto = mapearSaldoDisponivel(hoje);
        Map<Long, LocalDateTime> ultimaMovPorLote = mapearUltimaMovimentacao();

        return lotes.stream()
                .map(l -> mapper.toLoteEstoqueResumo(l, saldoPorProduto, ultimaMovPorLote))
                .toList();
    }

    @Transactional(readOnly = true)
    public IndicadoresEstoqueResponse calcularIndicadores() {
        SfarParametrosSnapshot parametros = obterParametros();
        LocalDate hoje = LocalDate.now();
        LocalDate limiteAlerta = hoje.plusDays(parametros.diasAlertaVencimento());
        LocalDateTime corteOciosos = LocalDateTime.now().minusDays(parametros.diasItemOcioso());

        List<Lote> todosLotes = loteRepository.pesquisarComDetalhes("", "", null);
        Map<Long, Integer> saldoPorProduto = mapearSaldoDisponivel(hoje);

        Set<Long> produtosComLoteAtivo = todosLotes.stream()
                .filter(l -> l.getQuantidadeAtual() > 0)
                .map(l -> l.getProduto().getId())
                .collect(Collectors.toSet());

        long totalLotesAtivos = todosLotes.stream()
                .filter(l -> l.getQuantidadeAtual() > 0)
                .count();

        long lotesVencidos = todosLotes.stream()
                .filter(l -> l.getQuantidadeAtual() > 0
                        && (l.getSituacao() == SituacaoLote.VENCIDO || l.getDataValidade().isBefore(hoje)))
                .count();

        long lotesVencendo60Dias = todosLotes.stream()
                .filter(l -> l.getQuantidadeAtual() > 0
                        && l.getSituacao() == SituacaoLote.DISPONIVEL
                        && !l.getDataValidade().isBefore(hoje)
                        && !l.getDataValidade().isAfter(limiteAlerta))
                .count();

        long produtosAbaixoMinimo = produtoRepository.findAll().stream()
                .filter(p -> p.isAtivo() && p.getEstoqueMinimo() > 0)
                .filter(p -> saldoPorProduto.getOrDefault(p.getId(), 0) < p.getEstoqueMinimo())
                .count();

        long lotesOciosos = loteRepository.findLotesOciososOuInserviveis(corteOciosos).size();

        return new IndicadoresEstoqueResponse(
                produtosComLoteAtivo.size(),
                totalLotesAtivos,
                lotesVencidos,
                lotesVencendo60Dias,
                produtosAbaixoMinimo,
                lotesOciosos,
                parametros.diasAlertaVencimento(),
                parametros.diasItemOcioso()
        );
    }

    @Transactional
    public LoteEstoqueResumoResponse registrarEntradaAvulsa(
            RegistrarEntradaAvulsaRequest request,
            String farmaceuticoUserId) {
        Farmaceutico farmaceutico = buscarFarmaceuticoLogado(farmaceuticoUserId);
        Produto produto = produtoRepository.findById(request.produtoId())
                .orElseThrow(() -> new IdNotFoundException(request.produtoId(), "Produto"));
        if (!produto.isAtivo()) {
            throw new SfarDomainException("Não é possível registrar entrada avulsa para um produto inativo.");
        }

        LocalDate hoje = LocalDate.now();
        Lote lote = Lote.criarNovo(
                produto,
                null,
                request.numeroLote(),
                request.fabricante(),
                request.dataFabricacao(),
                request.dataValidade(),
                request.quantidade(),
                request.valorUnitarioCompra(),
                request.localizacaoArmazenamento(),
                hoje);
        Lote salvo = loteRepository.save(lote);

        MovimentacaoEstoque mov = MovimentacaoEstoque.registrar(
                salvo,
                farmaceutico,
                TipoMovimentacao.ENTRADA_AVULSA,
                request.quantidade(),
                0,
                salvo.getQuantidadeAtual(),
                request.motivo(),
                request.observacao(),
                null,
                LocalDateTime.now());
        movimentacaoRepository.save(mov);

        return mapper.toLoteEstoqueResumo(salvo, mapearSaldoDisponivel(hoje), mapearUltimaMovimentacao());
    }

    @Transactional
    public LoteEstoqueResumoResponse alterarSituacao(
            Long loteId,
            AlterarSituacaoLoteRequest request,
            String farmaceuticoUserId) {
        buscarFarmaceuticoLogado(farmaceuticoUserId);
        Lote lote = loteRepository.findByIdWithLock(loteId)
                .orElseThrow(() -> new IdNotFoundException(loteId, "Lote"));
        LocalDate hoje = LocalDate.now();
        lote.alterarSituacao(request.situacao(), hoje);
        Lote salvo = loteRepository.save(lote);
        Map<Long, Integer> saldos = mapearSaldoDisponivel(hoje);
        if (request.situacao() != SituacaoLote.DISPONIVEL) {
            verificarENotificarEstoqueBaixo(salvo.getProduto(), saldos);
        }

        return mapper.toLoteEstoqueResumo(salvo, saldos, mapearUltimaMovimentacao());
    }

    @Transactional
    public LoteEstoqueResumoResponse alterarValidade(
            Long loteId,
            AlterarValidadeLoteRequest request,
            String farmaceuticoUserId) {
        Farmaceutico farmaceutico = buscarFarmaceuticoLogado(farmaceuticoUserId);
        Lote lote = loteRepository.findByIdWithLock(loteId)
                .orElseThrow(() -> new IdNotFoundException(loteId, "Lote"));
        LocalDate hoje = LocalDate.now();
        LocalDate anterior = lote.alterarValidade(request.novaDataValidade(), hoje);
        Lote salvo = loteRepository.save(lote);
        log.info("Lote {} (id={}) teve validade alterada de {} para {} por {} — motivo: {}",
                salvo.getNumeroLote(), salvo.getId(), anterior, salvo.getDataValidade(),
                farmaceutico.getNome(), request.justificativa().trim());
        Map<Long, Integer> saldos = mapearSaldoDisponivel(hoje);
        verificarENotificarEstoqueBaixo(salvo.getProduto(), saldos);
        return mapper.toLoteEstoqueResumo(salvo, saldos, mapearUltimaMovimentacao());
    }

    @Transactional
    public LoteEstoqueResumoResponse ajustarInventario(
            Long loteId,
            AjusteInventarioRequest request,
            String farmaceuticoUserId) {
        Farmaceutico farmaceutico = buscarFarmaceuticoLogado(farmaceuticoUserId);
        Lote lote = loteRepository.findByIdWithLock(loteId)
                .orElseThrow(() -> new IdNotFoundException(loteId, "Lote"));
        LocalDate hoje = LocalDate.now();
        int saldoAnterior = lote.ajustarSaldo(request.novoSaldo(), hoje);
        int diferencaAbsoluta = Math.abs(lote.getQuantidadeAtual() - saldoAnterior);
        Lote salvo = loteRepository.save(lote);

        MovimentacaoEstoque mov = MovimentacaoEstoque.registrar(
                salvo,
                farmaceutico,
                TipoMovimentacao.AJUSTE_INVENTARIO,
                diferencaAbsoluta,
                saldoAnterior,
                salvo.getQuantidadeAtual(),
                request.justificativa(),
                request.observacao(),
                null,
                LocalDateTime.now());
        movimentacaoRepository.save(mov);

        Map<Long, Integer> saldos = mapearSaldoDisponivel(hoje);
        verificarENotificarEstoqueBaixo(salvo.getProduto(), saldos);
        return mapper.toLoteEstoqueResumo(salvo, saldos, mapearUltimaMovimentacao());
    }

    @Transactional
    public LoteEstoqueResumoResponse registrarBaixaEspecial(
            Long loteId,
            BaixaEspecialLoteRequest request,
            String farmaceuticoUserId) {
        Farmaceutico farmaceutico = buscarFarmaceuticoLogado(farmaceuticoUserId);
        Lote lote = loteRepository.findByIdWithLock(loteId)
                .orElseThrow(() -> new IdNotFoundException(loteId, "Lote"));
        LocalDate hoje = LocalDate.now();
        int saldoAnterior = lote.debitarParaBaixaEspecial(request.quantidade(), hoje);
        Lote salvo = loteRepository.save(lote);

        MovimentacaoEstoque mov = MovimentacaoEstoque.registrar(
                salvo,
                farmaceutico,
                request.tipoBaixa().toTipoMovimentacao(),
                request.quantidade(),
                saldoAnterior,
                salvo.getQuantidadeAtual(),
                request.justificativa(),
                request.observacao(),
                null,
                LocalDateTime.now());
        movimentacaoRepository.save(mov);

        Map<Long, Integer> saldos = mapearSaldoDisponivel(hoje);
        verificarENotificarEstoqueBaixo(salvo.getProduto(), saldos);
        return mapper.toLoteEstoqueResumo(salvo, saldos, mapearUltimaMovimentacao());
    }

    @Transactional
    public Lote debitarParaDispensacao(
            Long loteId,
            int quantidade,
            Usuario responsavel,
            String motivo,
            String observacao,
            Long referenciaSolicitacaoId) {
        Lote lote = loteRepository.findByIdWithLock(loteId)
                .orElseThrow(() -> new IdNotFoundException(loteId, "Lote"));
        LocalDate hoje = LocalDate.now();
        int saldoAnterior = lote.debitarParaConsumo(quantidade, hoje);
        Lote salvo = loteRepository.save(lote);

        MovimentacaoEstoque mov = MovimentacaoEstoque.registrar(
                salvo,
                responsavel,
                TipoMovimentacao.SAIDA_DISPENSACAO,
                quantidade,
                saldoAnterior,
                salvo.getQuantidadeAtual(),
                motivo,
                observacao,
                referenciaSolicitacaoId,
                LocalDateTime.now());
        movimentacaoRepository.save(mov);
        verificarENotificarEstoqueBaixo(salvo.getProduto(), mapearSaldoDisponivel(hoje));
        return salvo;
    }

    @Transactional
    public Lote estornarDispensacao(
            Long loteId,
            int quantidade,
            Usuario responsavel,
            String motivo,
            String observacao,
            Long referenciaSolicitacaoId) {
        Lote lote = loteRepository.findByIdWithLock(loteId)
                .orElseThrow(() -> new IdNotFoundException(loteId, "Lote"));
        LocalDate hoje = LocalDate.now();
        int saldoAnterior = lote.estornarConsumo(quantidade, hoje);
        Lote salvo = loteRepository.save(lote);

        MovimentacaoEstoque mov = MovimentacaoEstoque.registrar(
                salvo,
                responsavel,
                TipoMovimentacao.ENTRADA_DEVOLUCAO,
                quantidade,
                saldoAnterior,
                salvo.getQuantidadeAtual(),
                motivo,
                observacao,
                referenciaSolicitacaoId,
                LocalDateTime.now());
        movimentacaoRepository.save(mov);
        return salvo;
    }

    @Transactional
    public Lote reservarParaKit(
            Long loteId,
            int quantidade,
            Usuario responsavel,
            String motivo,
            String observacao,
            Long referenciaSolicitacaoId) {
        Lote lote = loteRepository.findByIdWithLock(loteId)
                .orElseThrow(() -> new IdNotFoundException(loteId, "Lote"));
        LocalDate hoje = LocalDate.now();
        int saldoAnterior = lote.debitarParaConsumo(quantidade, hoje);
        Lote salvo = loteRepository.save(lote);

        MovimentacaoEstoque mov = MovimentacaoEstoque.registrar(
                salvo,
                responsavel,
                TipoMovimentacao.RESERVA_KIT,
                quantidade,
                saldoAnterior,
                salvo.getQuantidadeAtual(),
                motivo,
                observacao,
                referenciaSolicitacaoId,
                LocalDateTime.now());
        movimentacaoRepository.save(mov);
        verificarENotificarEstoqueBaixo(salvo.getProduto(), mapearSaldoDisponivel(hoje));
        return salvo;
    }

    @Transactional
    public Lote liberarReservaKit(
            Long loteId,
            int quantidade,
            Usuario responsavel,
            String motivo,
            String observacao,
            Long referenciaSolicitacaoId) {
        Lote lote = loteRepository.findByIdWithLock(loteId)
                .orElseThrow(() -> new IdNotFoundException(loteId, "Lote"));
        LocalDate hoje = LocalDate.now();
        int saldoAnterior = lote.estornarConsumo(quantidade, hoje);
        Lote salvo = loteRepository.save(lote);

        MovimentacaoEstoque mov = MovimentacaoEstoque.registrar(
                salvo,
                responsavel,
                TipoMovimentacao.LIBERACAO_RESERVA,
                quantidade,
                saldoAnterior,
                salvo.getQuantidadeAtual(),
                motivo,
                observacao,
                referenciaSolicitacaoId,
                LocalDateTime.now());
        movimentacaoRepository.save(mov);
        return salvo;
    }

    @Transactional
    public Lote registrarConversaoReservaEmDispensacao(
            Long loteId,
            int quantidade,
            Usuario responsavel,
            String motivo,
            String observacao,
            Long referenciaSolicitacaoId) {
        Lote lote = loteRepository.findByIdWithLock(loteId)
                .orElseThrow(() -> new IdNotFoundException(loteId, "Lote"));
        int saldoAtual = lote.getQuantidadeAtual();
        MovimentacaoEstoque mov = MovimentacaoEstoque.registrar(
                lote,
                responsavel,
                TipoMovimentacao.SAIDA_DISPENSACAO,
                quantidade,
                saldoAtual,
                saldoAtual,
                motivo,
                observacao,
                referenciaSolicitacaoId,
                LocalDateTime.now());
        movimentacaoRepository.save(mov);
        return lote;
    }

    @Transactional
    public Lote reintegrarDevolucao(
            Long loteId,
            int quantidade,
            Usuario responsavel,
            String motivo,
            String observacao,
            Long referenciaSolicitacaoId) {
        return estornarDispensacao(loteId, quantidade, responsavel, motivo, observacao, referenciaSolicitacaoId);
    }

    @Transactional
    public Lote registrarAuditoriaDescarteDevolucao(
            Long loteId,
            int quantidade,
            Usuario responsavel,
            String motivo,
            String observacao,
            Long referenciaSolicitacaoId) {
        Lote lote = loteRepository.findByIdWithLock(loteId)
                .orElseThrow(() -> new IdNotFoundException(loteId, "Lote"));
        int saldoAtual = lote.getQuantidadeAtual();
        MovimentacaoEstoque mov = MovimentacaoEstoque.registrar(
                lote,
                responsavel,
                TipoMovimentacao.SAIDA_DESCARTE,
                quantidade,
                saldoAtual,
                saldoAtual,
                motivo,
                observacao,
                referenciaSolicitacaoId,
                LocalDateTime.now());
        movimentacaoRepository.save(mov);
        return lote;
    }

    @Transactional(readOnly = true)
    public Map<Long, Integer> consultarSaldoDisponivelPorProdutos() {
        return mapearSaldoDisponivel(LocalDate.now());
    }

    @Transactional
    public int marcarLotesVencidos() {
        LocalDate hoje = LocalDate.now();
        List<Lote> expirados = loteRepository.findLotesExpiradosNaoMarcados(hoje);
        int atualizados = 0;
        java.util.Set<Produto> produtosAfetados = new java.util.LinkedHashSet<>();
        for (Lote lote : expirados) {
            if (lote.marcarVencidoSeExpirado(hoje)) {
                loteRepository.save(lote);
                produtosAfetados.add(lote.getProduto());
                notificacaoService.notificarFarmaceuticos(
                        "Lote vencido: " + lote.getNumeroLote(),
                        "O lote " + lote.getNumeroLote() + " (" + lote.getProduto().getNome()
                                + ") expirou em " + lote.getDataValidade() + " com saldo de "
                                + lote.getQuantidadeAtual() + " unidade(s).",
                        TipoReferenciaNotificacao.LOTE_VENCIMENTO,
                        lote.getId(),
                        false);
                atualizados++;
            }
        }
        if (!produtosAfetados.isEmpty()) {
            Map<Long, Integer> saldos = mapearSaldoDisponivel(hoje);
            for (Produto prod : produtosAfetados) {
                verificarENotificarEstoqueBaixo(prod, saldos);
            }
        }
        if (atualizados > 0) {
            log.info("Rotina SFAR: {} lote(s) marcados como VENCIDO.", atualizados);
        }
        return atualizados;
    }

    @Transactional
    public int gerarAlertasLotesVencendo() {
        LocalDate hoje = LocalDate.now();
        LocalDate limite = hoje.plusDays(obterParametros().diasAlertaVencimento());
        List<Lote> lotes = loteRepository.pesquisarComDetalhes("", "", SituacaoLote.DISPONIVEL);
        int alertados = 0;
        for (Lote lote : lotes) {
            if (lote.getQuantidadeAtual() > 0
                    && !lote.getDataValidade().isBefore(hoje)
                    && !lote.getDataValidade().isAfter(limite)) {
                notificacaoService.notificarFarmaceuticos(
                        "Lote próximo do vencimento: " + lote.getNumeroLote(),
                        "O lote " + lote.getNumeroLote() + " (" + lote.getProduto().getNome()
                                + ") vence em " + lote.getDataValidade() + " (saldo: "
                                + lote.getQuantidadeAtual() + ").",
                        TipoReferenciaNotificacao.LOTE_VENCIMENTO,
                        lote.getId(),
                        true);
                alertados++;
            }
        }
        return alertados;
    }

    @Transactional
    public int gerarAlertasEstoqueBaixo() {
        LocalDate hoje = LocalDate.now();
        Map<Long, Integer> saldos = mapearSaldoDisponivel(hoje);
        int alertados = 0;
        for (Produto produto : produtoRepository.findAll()) {
            if (produto.isAtivo() && produto.getEstoqueMinimo() > 0) {
                int saldoAtual = saldos.getOrDefault(produto.getId(), 0);
                if (saldoAtual < produto.getEstoqueMinimo()) {
                    verificarENotificarEstoqueBaixo(produto, saldos);
                    alertados++;
                }
            }
        }
        return alertados;
    }

    private void verificarENotificarEstoqueBaixo(Produto produto, Map<Long, Integer> saldosDisponiveis) {
        if (produto == null || produto.getEstoqueMinimo() <= 0) {
            return;
        }
        int saldoAtual = saldosDisponiveis.getOrDefault(produto.getId(), 0);
        if (saldoAtual < produto.getEstoqueMinimo()) {
            notificacaoService.notificarFarmaceuticos(
                    "Estoque baixo: " + produto.getNome(),
                    "O produto " + produto.getCodigo() + " — " + produto.getNome()
                            + " atingiu saldo disponível de " + saldoAtual
                            + " unidade(s) (mínimo configurado: " + produto.getEstoqueMinimo() + ").",
                    TipoReferenciaNotificacao.ESTOQUE_BAIXO,
                    produto.getId(),
                    true);
        }
    }

    @Transactional(readOnly = true)
    public List<MovimentacaoResumoResponse> listarMovimentacoes(
            Long loteId,
            Long produtoId,
            TipoMovimentacao tipo,
            LocalDate dataInicio,
            LocalDate dataFim) {
        if (dataInicio != null && dataFim != null && dataInicio.isAfter(dataFim)) {
            throw new SfarDomainException("A data inicial não pode ser posterior à data final.");
        }
        LocalDateTime inicio = dataInicio != null ? dataInicio.atStartOfDay() : null;
        LocalDateTime fim = dataFim != null ? dataFim.atTime(23, 59, 59) : null;
        return movimentacaoRepository.pesquisarResumo(loteId, produtoId, tipo, inicio, fim);
    }

    private Farmaceutico buscarFarmaceuticoLogado(String userId) {
        Farmaceutico farmaceutico = farmaceuticoRepository.findByUserId(userId)
                .orElseThrow(() -> new ResourceNotFoundException("Farmacêutico", "userId", userId));
        if (!farmaceutico.isAtivo() || Boolean.TRUE.equals(farmaceutico.getDeleted())) {
            throw new ForbiddenOperationException("Sua conta de farmacêutico está inativa.");
        }
        return farmaceutico;
    }

    private Map<Long, Integer> mapearSaldoDisponivel(LocalDate hoje) {
        Map<Long, Integer> mapa = new HashMap<>();
        for (Object[] row : loteRepository.somarSaldoDisponivelPorProduto(hoje)) {
            Long produtoId = ((Number) row[0]).longValue();
            int total = ((Number) row[1]).intValue();
            mapa.put(produtoId, total);
        }
        return mapa;
    }

    private Map<Long, LocalDateTime> mapearUltimaMovimentacao() {
        Map<Long, LocalDateTime> mapa = new HashMap<>();
        for (Object[] row : loteRepository.findUltimaMovimentacaoPorLote()) {
            Long loteId = ((Number) row[0]).longValue();
            LocalDateTime dataHora = (LocalDateTime) row[1];
            mapa.put(loteId, dataHora);
        }
        return mapa;
    }
}
