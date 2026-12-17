package br.edu.ufape.hvu.sfar.estoque;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;
import java.util.Optional;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import br.edu.ufape.hvu.sfar.estoque.application.EstoqueMapper;
import br.edu.ufape.hvu.sfar.estoque.application.EstoqueScheduler;
import br.edu.ufape.hvu.sfar.estoque.application.EstoqueService;
import br.edu.ufape.hvu.sfar.estoque.domain.Lote;
import br.edu.ufape.hvu.sfar.estoque.domain.LoteRepository;
import br.edu.ufape.hvu.sfar.estoque.domain.MovimentacaoEstoque;
import br.edu.ufape.hvu.sfar.estoque.domain.MovimentacaoEstoqueRepository;
import br.edu.ufape.hvu.sfar.estoque.domain.SituacaoLote;
import br.edu.ufape.hvu.sfar.estoque.domain.TipoBaixaEspecial;
import br.edu.ufape.hvu.sfar.estoque.domain.TipoMovimentacao;
import br.edu.ufape.hvu.sfar.estoque.dto.AjusteInventarioRequest;
import br.edu.ufape.hvu.sfar.estoque.dto.AlterarSituacaoLoteRequest;
import br.edu.ufape.hvu.sfar.estoque.dto.BaixaEspecialLoteRequest;
import br.edu.ufape.hvu.sfar.farmaceutico.domain.Farmaceutico;
import br.edu.ufape.hvu.sfar.farmaceutico.domain.FarmaceuticoRepository;
import br.edu.ufape.hvu.sfar.notificacao.application.NotificacaoService;
import br.edu.ufape.hvu.sfar.produto.domain.Produto;
import br.edu.ufape.hvu.sfar.produto.domain.ProdutoRepository;
import br.edu.ufape.hvu.sfar.shared.domain.SfarDomainException;

@ExtendWith(MockitoExtension.class)
class EstoqueServiceTest {

    @Mock
    private LoteRepository loteRepository;
    @Mock
    private MovimentacaoEstoqueRepository movimentacaoRepository;
    @Mock
    private ProdutoRepository produtoRepository;
    @Mock
    private FarmaceuticoRepository farmaceuticoRepository;
    @Mock
    private NotificacaoService notificacaoService;

    private EstoqueService service;
    private Farmaceutico farmaceutico;
    private Produto produto;

    @BeforeEach
    void setUp() {
        service = new EstoqueService(
                loteRepository,
                movimentacaoRepository,
                produtoRepository,
                farmaceuticoRepository,
                new EstoqueMapper(),
                notificacaoService
        );

        farmaceutico = new Farmaceutico();
        farmaceutico.setId(1L);
        farmaceutico.setUserId("farma-uuid");
        farmaceutico.setNome("Dra. Ana");
        farmaceutico.setCrf("CRF-PE 1001");

        produto = new Produto();
        produto.setId(10L);
        produto.setCodigo("MED-001");
        produto.setNome("Amoxicilina");
        produto.setCategoria("Medicamento");
        produto.setUnidadeMedida("FR");
        produto.setEstoqueMinimo(10);
        produto.setAtivo(true);
    }

    @Test
    void loteDeveZerarParaEsgotadoEBloquearDebitoAcimaDoSaldo() {
        LocalDate hoje = LocalDate.now();
        Lote lote = Lote.criarNovo(
                produto, null, "LOT-1", "Lab A",
                hoje.minusDays(10), hoje.plusMonths(6),
                20, new BigDecimal("12.50"), "A1", hoje);

        assertThat(lote.getSituacao()).isEqualTo(SituacaoLote.DISPONIVEL);

        assertThatThrownBy(() -> lote.debitarParaBaixaEspecial(25, hoje))
                .isInstanceOf(SfarDomainException.class)
                .hasMessageContaining("Saldo insuficiente");

        int anterior = lote.debitarParaBaixaEspecial(20, hoje);
        assertThat(anterior).isEqualTo(20);
        assertThat(lote.getQuantidadeAtual()).isZero();
        assertThat(lote.getSituacao()).isEqualTo(SituacaoLote.ESGOTADO);
    }

    @Test
    void loteVencidoNaoPodeVoltarParaDisponivel() {
        LocalDate hoje = LocalDate.now();
        Lote lote = Lote.criarNovo(
                produto, null, "LOT-VENC", "Lab A",
                hoje.minusYears(1), hoje.minusDays(1),
                15, new BigDecimal("5.00"), null, hoje);

        assertThat(lote.getSituacao()).isEqualTo(SituacaoLote.VENCIDO);
        assertThatThrownBy(() -> lote.alterarSituacao(SituacaoLote.DISPONIVEL, hoje))
                .isInstanceOf(SfarDomainException.class)
                .hasMessageContaining("vencida");
    }

    @Test
    void ajustarInventarioDeveAtualizarSaldoERegistrarMovimentacaoAuditavel() {
        LocalDate hoje = LocalDate.now();
        Lote lote = Lote.criarNovo(
                produto, null, "LOT-AJ", "Lab A",
                hoje.minusDays(30), hoje.plusMonths(12),
                50, new BigDecimal("10.00"), "P1", hoje);
        lote.setId(99L);

        when(farmaceuticoRepository.findByUserId("farma-uuid")).thenReturn(Optional.of(farmaceutico));
        when(loteRepository.findByIdWithLock(99L)).thenReturn(Optional.of(lote));
        when(loteRepository.save(any(Lote.class))).thenAnswer(inv -> inv.getArgument(0));
        when(loteRepository.somarSaldoDisponivelPorProduto(any())).thenReturn(List.of());
        when(loteRepository.findUltimaMovimentacaoPorLote()).thenReturn(List.of());

        var res = service.ajustarInventario(
                99L, new AjusteInventarioRequest(42, "Contagem mensal", "Divergência de 8 unidades"), "farma-uuid");

        assertThat(res.quantidadeAtual()).isEqualTo(42);
        ArgumentCaptor<MovimentacaoEstoque> movCaptor = ArgumentCaptor.forClass(MovimentacaoEstoque.class);
        verify(movimentacaoRepository).save(movCaptor.capture());
        assertThat(movCaptor.getValue().getTipoMovimentacao()).isEqualTo(TipoMovimentacao.AJUSTE_INVENTARIO);
        assertThat(movCaptor.getValue().getSaldoAnterior()).isEqualTo(50);
        assertThat(movCaptor.getValue().getSaldoPosterior()).isEqualTo(42);
        assertThat(movCaptor.getValue().getQuantidade()).isEqualTo(8);
    }

    @Test
    void registrarBaixaEspecialPorDoacaoDeveRegistrarTipoSaidaDoacao() {
        LocalDate hoje = LocalDate.now();
        Lote lote = Lote.criarNovo(
                produto, null, "LOT-DOA", "Lab A",
                hoje.minusDays(30), hoje.plusMonths(12),
                30, new BigDecimal("10.00"), "P1", hoje);
        lote.setId(100L);

        when(farmaceuticoRepository.findByUserId("farma-uuid")).thenReturn(Optional.of(farmaceutico));
        when(loteRepository.findByIdWithLock(100L)).thenReturn(Optional.of(lote));
        when(loteRepository.save(any(Lote.class))).thenAnswer(inv -> inv.getArgument(0));
        when(loteRepository.somarSaldoDisponivelPorProduto(any())).thenReturn(List.of());
        when(loteRepository.findUltimaMovimentacaoPorLote()).thenReturn(List.of());

        var res = service.registrarBaixaEspecial(
                100L,
                new BaixaEspecialLoteRequest(TipoBaixaEspecial.DOACAO, 10, "Termo de doação #12", null),
                "farma-uuid");

        assertThat(res.quantidadeAtual()).isEqualTo(20);
        ArgumentCaptor<MovimentacaoEstoque> movCaptor = ArgumentCaptor.forClass(MovimentacaoEstoque.class);
        verify(movimentacaoRepository).save(movCaptor.capture());
        assertThat(movCaptor.getValue().getTipoMovimentacao()).isEqualTo(TipoMovimentacao.SAIDA_DOACAO);
    }

    @Test
    void marcarLotesVencidosDeveAtualizarSomenteExpiradosComSaldo() {
        LocalDate hoje = LocalDate.now();
        Lote expirado = Lote.criarNovo(
                produto, null, "LOT-EXP", "Lab A",
                hoje.minusMonths(12), hoje.plusDays(1),
                10, new BigDecimal("5.00"), null, hoje);
        expirado.setDataValidade(hoje.minusDays(2));

        when(loteRepository.findLotesExpiradosNaoMarcados(hoje)).thenReturn(List.of(expirado));

        int total = service.marcarLotesVencidos();

        assertThat(total).isEqualTo(1);
        assertThat(expirado.getSituacao()).isEqualTo(SituacaoLote.VENCIDO);
        verify(loteRepository).save(expirado);
    }

    @Test
    void alterarSituacaoParaQuarentenaDevePermitirQuandoComSaldo() {
        LocalDate hoje = LocalDate.now();
        Lote lote = Lote.criarNovo(
                produto, null, "LOT-Q", "Lab A",
                hoje.minusDays(10), hoje.plusMonths(6),
                15, new BigDecimal("5.00"), null, hoje);
        lote.setId(101L);

        when(farmaceuticoRepository.findByUserId("farma-uuid")).thenReturn(Optional.of(farmaceutico));
        when(loteRepository.findByIdWithLock(101L)).thenReturn(Optional.of(lote));
        when(loteRepository.save(any(Lote.class))).thenAnswer(inv -> inv.getArgument(0));
        when(loteRepository.somarSaldoDisponivelPorProduto(any())).thenReturn(List.of());
        when(loteRepository.findUltimaMovimentacaoPorLote()).thenReturn(List.of());

        var res = service.alterarSituacao(
                101L, new AlterarSituacaoLoteRequest(SituacaoLote.QUARENTENA, "Desvio de temperatura"), "farma-uuid");

        assertThat(res.situacao()).isEqualTo(SituacaoLote.QUARENTENA);
    }

    @Test
    void alterarSituacaoParaVencidoDeveRejeitarLoteDentroDaValidadeOuEsgotado() {
        LocalDate hoje = LocalDate.now();
        Lote valido = Lote.criarNovo(
                produto, null, "LOT-VAL", "Lab A",
                hoje.minusDays(10), hoje.plusMonths(3),
                10, new BigDecimal("5.00"), null, hoje);

        assertThatThrownBy(() -> valido.alterarSituacao(SituacaoLote.VENCIDO, hoje))
                .isInstanceOf(SfarDomainException.class)
                .hasMessageContaining("prazo de validade");

        valido.ajustarSaldo(0, hoje);
        assertThat(valido.getSituacao()).isEqualTo(SituacaoLote.ESGOTADO);
        valido.setDataValidade(hoje.minusDays(5));
        assertThatThrownBy(() -> valido.alterarSituacao(SituacaoLote.VENCIDO, hoje))
                .isInstanceOf(SfarDomainException.class)
                .hasMessageContaining("esgotado");
    }

    @Test
    void estoqueSchedulerDeveExecutarVencidosValidadeEEstoqueBaixo() {
        EstoqueService mockEstoque = org.mockito.Mockito.mock(EstoqueService.class);
        EstoqueScheduler scheduler = new EstoqueScheduler(mockEstoque);

        scheduler.executarRotinaDiariaLotesVencidos();

        verify(mockEstoque).marcarLotesVencidos();
        verify(mockEstoque).gerarAlertasLotesVencendo();
        verify(mockEstoque).gerarAlertasEstoqueBaixo();
    }
}
