package br.edu.ufape.hvu.sfar.shared.seed;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.concurrent.atomic.AtomicLong;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.boot.DefaultApplicationArguments;
import br.edu.ufape.hvu.model.Medico;
import br.edu.ufape.hvu.sfar.estoque.domain.Lote;
import br.edu.ufape.hvu.sfar.estoque.domain.LoteRepository;
import br.edu.ufape.hvu.sfar.estoque.domain.MovimentacaoEstoque;
import br.edu.ufape.hvu.sfar.estoque.domain.MovimentacaoEstoqueRepository;
import br.edu.ufape.hvu.sfar.estoque.domain.NotaEntrada;
import br.edu.ufape.hvu.sfar.estoque.domain.NotaEntradaRepository;
import br.edu.ufape.hvu.sfar.estoque.seed.EstoqueSfarSeeder;
import br.edu.ufape.hvu.sfar.farmaceutico.domain.Farmaceutico;
import br.edu.ufape.hvu.sfar.farmaceutico.domain.FarmaceuticoRepository;
import br.edu.ufape.hvu.sfar.farmaceutico.seed.FarmaceuticoSfarSeeder;
import br.edu.ufape.hvu.sfar.fornecedor.domain.Fornecedor;
import br.edu.ufape.hvu.sfar.fornecedor.domain.FornecedorRepository;
import br.edu.ufape.hvu.sfar.fornecedor.seed.FornecedorSfarSeeder;
import br.edu.ufape.hvu.sfar.notificacao.domain.Notificacao;
import br.edu.ufape.hvu.sfar.notificacao.domain.NotificacaoRepository;
import br.edu.ufape.hvu.sfar.notificacao.seed.NotificacaoSfarSeeder;
import br.edu.ufape.hvu.sfar.produto.domain.Produto;
import br.edu.ufape.hvu.sfar.produto.domain.ProdutoRepository;
import br.edu.ufape.hvu.sfar.produto.seed.ProdutoSfarSeeder;
import br.edu.ufape.hvu.sfar.shared.domain.ExpedienteSfarPolicy;
import br.edu.ufape.hvu.sfar.shared.domain.PrazoUtilCalculator;
import br.edu.ufape.hvu.sfar.shared.integration.MedicoLookupPort;
import br.edu.ufape.hvu.sfar.shared.integration.MedicoResumoSfar;
import br.edu.ufape.hvu.sfar.solicitacao.domain.ModeloKit;
import br.edu.ufape.hvu.sfar.solicitacao.domain.ModeloKitRepository;
import br.edu.ufape.hvu.sfar.solicitacao.domain.Solicitacao;
import br.edu.ufape.hvu.sfar.solicitacao.domain.SolicitacaoRepository;
import br.edu.ufape.hvu.sfar.solicitacao.seed.SolicitacaoSfarSeeder;

@ExtendWith(MockitoExtension.class)
class SfarSeedOrchestratorTest {

    @Mock
    private FarmaceuticoRepository farmaceuticoRepository;

    @Mock
    private FornecedorRepository fornecedorRepository;

    @Mock
    private ProdutoRepository produtoRepository;

    @Mock
    private NotaEntradaRepository notaEntradaRepository;

    @Mock
    private LoteRepository loteRepository;

    @Mock
    private MovimentacaoEstoqueRepository movimentacaoRepository;

    @Mock
    private SolicitacaoRepository solicitacaoRepository;

    @Mock
    private ModeloKitRepository modeloKitRepository;

    @Mock
    private NotificacaoRepository notificacaoRepository;

    @Mock
    private MedicoLookupPort medicoLookupPort;

    @Test
    void deveExecutarSeedersEmOrdemESerIdempotenteEmReexecucao() {
        AtomicLong seq = new AtomicLong(1L);
        Map<String, Farmaceutico> farmasByUserId = new HashMap<>();
        Set<String> crfsSalvos = new HashSet<>();
        when(farmaceuticoRepository.findByUserId(anyString()))
                .thenAnswer(inv -> Optional.ofNullable(farmasByUserId.get(inv.getArgument(0))));
        when(farmaceuticoRepository.existsByCrf(anyString())).thenAnswer(inv -> crfsSalvos.contains(inv.getArgument(0)));
        when(farmaceuticoRepository.save(any(Farmaceutico.class))).thenAnswer(inv -> {
            Farmaceutico f = inv.getArgument(0);
            if (f.getId() == 0L) f.setId(seq.getAndIncrement());
            crfsSalvos.add(f.getCrf());
            farmasByUserId.put(f.getUserId(), f);
            return f;
        });

        Map<String, Fornecedor> fornecedoresByCnpj = new HashMap<>();
        when(fornecedorRepository.existsByCnpj(anyString()))
                .thenAnswer(inv -> fornecedoresByCnpj.containsKey(inv.getArgument(0)));
        when(fornecedorRepository.findByCnpj(anyString()))
                .thenAnswer(inv -> Optional.ofNullable(fornecedoresByCnpj.get(inv.getArgument(0))));
        when(fornecedorRepository.save(any(Fornecedor.class))).thenAnswer(inv -> {
            Fornecedor f = inv.getArgument(0);
            if (f.getId() == 0L) f.setId(seq.getAndIncrement());
            fornecedoresByCnpj.put(f.getCnpj(), f);
            return f;
        });

        Map<String, Produto> produtosByCodigo = new HashMap<>();
        when(produtoRepository.existsByCodigo(anyString()))
                .thenAnswer(inv -> produtosByCodigo.containsKey(inv.getArgument(0)));
        when(produtoRepository.findByCodigo(anyString()))
                .thenAnswer(inv -> Optional.ofNullable(produtosByCodigo.get(inv.getArgument(0))));
        when(produtoRepository.save(any(Produto.class))).thenAnswer(inv -> {
            Produto p = inv.getArgument(0);
            if (p.getId() == 0L) p.setId(seq.getAndIncrement());
            produtosByCodigo.put(p.getCodigo(), p);
            return p;
        });

        Map<String, NotaEntrada> notasSalvas = new HashMap<>();
        when(notaEntradaRepository.findByFornecedorIdAndNumeroNotaFiscalIgnoreCaseAndSerieIgnoreCase(
                anyLong(), anyString(), anyString()))
                .thenAnswer(inv -> Optional.ofNullable(notasSalvas.get(
                        inv.getArgument(0) + "|" + inv.getArgument(1) + "|" + inv.getArgument(2))));
        when(notaEntradaRepository.save(any(NotaEntrada.class))).thenAnswer(inv -> {
            NotaEntrada n = inv.getArgument(0);
            if (n.getId() == null) n.setId(seq.getAndIncrement());
            notasSalvas.put(n.getFornecedor().getId() + "|" + n.getNumeroNotaFiscal() + "|" + n.getSerie(), n);
            return n;
        });

        Set<String> lotesSalvos = new HashSet<>();
        when(loteRepository.existsByProdutoIdAndNumeroLoteIgnoreCase(anyLong(), anyString()))
                .thenAnswer(inv -> lotesSalvos.contains(inv.getArgument(0) + "|" + inv.getArgument(1)));
        when(loteRepository.save(any(Lote.class))).thenAnswer(inv -> {
            Lote l = inv.getArgument(0);
            if (l.getId() == null) l.setId(seq.getAndIncrement());
            lotesSalvos.add(l.getProduto().getId() + "|" + l.getNumeroLote());
            return l;
        });
        when(movimentacaoRepository.save(any(MovimentacaoEstoque.class)))
                .thenAnswer(inv -> inv.getArgument(0));

        Medico medicoSeed = new Medico();
        medicoSeed.setId(99L);
        medicoSeed.setNome("Dr. Médico Dev");
        medicoSeed.setCrmv("CRMV-PE 0001");
        medicoSeed.setUserId("kc-medico-seed");
        when(medicoLookupPort.listarTodos())
                .thenReturn(List.of(new MedicoResumoSfar(
                        99L, "kc-medico-seed", "Dr. Médico Dev", "CRMV-PE 0001", "medico@hvu.edu.br")));
        when(medicoLookupPort.buscarEntidadePorUserId("kc-medico-seed")).thenReturn(Optional.of(medicoSeed));

        Set<String> protocolosSalvos = new HashSet<>();
        when(solicitacaoRepository.existsByNumeroProtocolo(anyString()))
                .thenAnswer(inv -> protocolosSalvos.contains(inv.getArgument(0)));
        when(solicitacaoRepository.save(any(Solicitacao.class))).thenAnswer(inv -> {
            Solicitacao s = inv.getArgument(0);
            if (s.getId() == null) s.setId(seq.getAndIncrement());
            protocolosSalvos.add(s.getNumeroProtocolo());
            return s;
        });

        Set<String> modelosSalvos = new HashSet<>();
        when(modeloKitRepository.existsByNomeIgnoreCase(anyString()))
                .thenAnswer(inv -> modelosSalvos.contains(inv.getArgument(0)));
        when(modeloKitRepository.save(any(ModeloKit.class))).thenAnswer(inv -> {
            ModeloKit m = inv.getArgument(0);
            if (m.getId() == null) m.setId(seq.getAndIncrement());
            modelosSalvos.add(m.getNome());
            return m;
        });

        Set<String> notifsSalvas = new HashSet<>();
        when(notificacaoRepository.existsByDestinatarioIdAndTituloIgnoreCase(anyLong(), anyString()))
                .thenAnswer(inv -> notifsSalvas.contains(inv.getArgument(0) + "|" + inv.getArgument(1)));
        when(notificacaoRepository.save(any(Notificacao.class))).thenAnswer(inv -> {
            Notificacao n = inv.getArgument(0);
            if (n.getId() == null) n.setId(seq.getAndIncrement());
            notifsSalvas.add(n.getDestinatario().getId() + "|" + n.getTitulo());
            return n;
        });

        SfarSeedOrchestrator orchestrator = new SfarSeedOrchestrator(List.of(
                new FarmaceuticoSfarSeeder(farmaceuticoRepository),
                new FornecedorSfarSeeder(fornecedorRepository),
                new ProdutoSfarSeeder(produtoRepository),
                new EstoqueSfarSeeder(
                        farmaceuticoRepository,
                        fornecedorRepository,
                        produtoRepository,
                        notaEntradaRepository,
                        loteRepository,
                        movimentacaoRepository),
                new SolicitacaoSfarSeeder(
                        solicitacaoRepository,
                        modeloKitRepository,
                        produtoRepository,
                        farmaceuticoRepository,
                        medicoLookupPort,
                        new PrazoUtilCalculator(new ExpedienteSfarPolicy())),
                new NotificacaoSfarSeeder(notificacaoRepository, farmaceuticoRepository)
        ));

        DefaultApplicationArguments args = new DefaultApplicationArguments();
        orchestrator.run(args);
        orchestrator.run(args);

        assertThat(crfsSalvos).hasSize(1);
        assertThat(fornecedoresByCnpj).hasSize(3);
        assertThat(produtosByCodigo).hasSize(6);
        assertThat(notasSalvas).hasSize(2);
        assertThat(lotesSalvos).hasSize(6);
        assertThat(protocolosSalvos).hasSize(3);
        assertThat(modelosSalvos).hasSize(1);
        assertThat(notifsSalvas).hasSize(2);

        verify(farmaceuticoRepository, times(1)).save(any(Farmaceutico.class));
        verify(fornecedorRepository, times(3)).save(any(Fornecedor.class));
        verify(produtoRepository, times(6)).save(any(Produto.class));
        verify(notaEntradaRepository, times(2)).save(any(NotaEntrada.class));
        verify(loteRepository, times(6)).save(any(Lote.class));
        verify(movimentacaoRepository, times(6)).save(any(MovimentacaoEstoque.class));
        verify(solicitacaoRepository, times(3)).save(any(Solicitacao.class));
        verify(modeloKitRepository, times(1)).save(any(ModeloKit.class));
        verify(notificacaoRepository, times(2)).save(any(Notificacao.class));
    }
}
