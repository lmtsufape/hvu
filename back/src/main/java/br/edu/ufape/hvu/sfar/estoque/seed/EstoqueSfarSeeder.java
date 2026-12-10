package br.edu.ufape.hvu.sfar.estoque.seed;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.Optional;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.context.annotation.Profile;
import org.springframework.core.annotation.Order;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;
import br.edu.ufape.hvu.sfar.estoque.domain.Lote;
import br.edu.ufape.hvu.sfar.estoque.domain.LoteRepository;
import br.edu.ufape.hvu.sfar.estoque.domain.MovimentacaoEstoque;
import br.edu.ufape.hvu.sfar.estoque.domain.MovimentacaoEstoqueRepository;
import br.edu.ufape.hvu.sfar.estoque.domain.NotaEntrada;
import br.edu.ufape.hvu.sfar.estoque.domain.NotaEntradaRepository;
import br.edu.ufape.hvu.sfar.estoque.domain.SituacaoLote;
import br.edu.ufape.hvu.sfar.estoque.domain.TipoMovimentacao;
import br.edu.ufape.hvu.sfar.farmaceutico.domain.Farmaceutico;
import br.edu.ufape.hvu.sfar.farmaceutico.domain.FarmaceuticoRepository;
import br.edu.ufape.hvu.sfar.farmaceutico.seed.FarmaceuticoSfarSeeder;
import br.edu.ufape.hvu.sfar.fornecedor.domain.Fornecedor;
import br.edu.ufape.hvu.sfar.fornecedor.domain.FornecedorRepository;
import br.edu.ufape.hvu.sfar.produto.domain.Produto;
import br.edu.ufape.hvu.sfar.produto.domain.ProdutoRepository;
import br.edu.ufape.hvu.sfar.shared.seed.SfarSeeder;
import lombok.RequiredArgsConstructor;

@Component
@Order(40)
@Profile({ "dev", "docker" })
@ConditionalOnProperty(name = "sfar.seed.enabled", havingValue = "true", matchIfMissing = false)
@RequiredArgsConstructor
public class EstoqueSfarSeeder implements SfarSeeder {

    private static final Logger log = LoggerFactory.getLogger(EstoqueSfarSeeder.class);

    private final FarmaceuticoRepository farmaceuticoRepository;
    private final FornecedorRepository fornecedorRepository;
    private final ProdutoRepository produtoRepository;
    private final NotaEntradaRepository notaEntradaRepository;
    private final LoteRepository loteRepository;
    private final MovimentacaoEstoqueRepository movimentacaoRepository;

    @Override
    public String nome() {
        return "estoque";
    }

    @Override
    @Transactional
    public void seed() {
        Optional<Farmaceutico> farmaOpt = farmaceuticoRepository.findByUserId(FarmaceuticoSfarSeeder.DEV_KEYCLOAK_USER_ID);
        if (farmaOpt.isEmpty()) {
            return;
        }
        Farmaceutico farma = farmaOpt.get();

        Optional<Fornecedor> forn1Opt = fornecedorRepository.findByCnpj("11222333000181");
        Optional<Fornecedor> forn2Opt = fornecedorRepository.findByCnpj("04252011000110");
        if (forn1Opt.isEmpty() || forn2Opt.isEmpty()) {
            return;
        }

        LocalDate hoje = LocalDate.now();
        NotaEntrada nf1 = obterOuCriarNota(
                forn1Opt.get(), farma, "NF-2026-0001", "1",
                hoje.minusDays(15), hoje.minusDays(12),
                new BigDecimal("4320.00"), "23000.001245/2026-10",
                "Conferido conforme nota e condições térmicas preservadas");

        NotaEntrada nf2 = obterOuCriarNota(
                forn2Opt.get(), farma, "NF-2026-0002", "1",
                hoje.minusDays(130), hoje.minusDays(125),
                new BigDecimal("980.00"), "23000.000910/2026-44",
                "Ateste técnico realizado no recebimento");

        // 1. Lote normal disponível (MED-001)
        criarLoteSeAusente("MED-001", nf1, farma, "L-AMOX-2601", "VetPharma Brasil",
                hoje.minusMonths(2), hoje.plusMonths(14), 60, new BigDecimal("48.50"),
                "Prateleira A2", SituacaoLote.DISPONIVEL, LocalDateTime.now().minusDays(12));

        // 2. Lote vencendo em 20 dias (KPI vencendo <= 60 dias) — MED-002 (Controlado)
        criarLoteSeAusente("MED-002", nf1, farma, "L-TRAM-2602", "Cristália Vet",
                hoje.minusMonths(10), hoje.plusDays(20), 40, new BigDecimal("9.80"),
                "Cofre Controlados C1", SituacaoLote.DISPONIVEL, LocalDateTime.now().minusDays(12));

        // 3. Lote abaixo do estoque mínimo (estoqueMinimo=10, saldo=4) — MED-003
        criarLoteSeAusente("MED-003", nf1, farma, "L-PROP-2603", "BioVet Anestésicos",
                hoje.minusMonths(3), hoje.plusMonths(8), 4, new BigDecimal("34.90"),
                "Geladeira 01", SituacaoLote.DISPONIVEL, LocalDateTime.now().minusDays(5));

        // 4. Lote vencido (KPI validade vencida) — MAT-001
        criarLoteSeAusente("MAT-001", nf2, farma, "L-SER-2409", "MedPlast Hospitalar",
                hoje.minusYears(2), hoje.minusDays(10), 25, new BigDecimal("0.85"),
                "Área de Segregação", SituacaoLote.VENCIDO, LocalDateTime.now().minusDays(125));

        // 5. Lote ocioso (> 90 dias sem movimentação) — INS-001
        criarLoteSeAusente("INS-001", nf2, farma, "L-SUT-2501", "CirurgiVet Ltda",
                hoje.minusMonths(8), hoje.plusMonths(10), 50, new BigDecimal("6.40"),
                "Armário Cirúrgico B1", SituacaoLote.DISPONIVEL, LocalDateTime.now().minusDays(125));

        // 6. Lote em quarentena — MAT-001
        criarLoteSeAusente("MAT-001", nf1, farma, "L-SER-2604", "MedPlast Hospitalar",
                hoje.minusMonths(1), hoje.plusMonths(18), 150, new BigDecimal("0.85"),
                "Quarentena Q1", SituacaoLote.QUARENTENA, LocalDateTime.now().minusDays(10));
    }

    private NotaEntrada obterOuCriarNota(
            Fornecedor fornecedor,
            Farmaceutico farma,
            String numero,
            String serie,
            LocalDate emissao,
            LocalDate recebimento,
            BigDecimal valorTotal,
            String processo,
            String ateste) {
        return notaEntradaRepository
                .findByFornecedorIdAndNumeroNotaFiscalIgnoreCaseAndSerieIgnoreCase(fornecedor.getId(), numero, serie)
                .orElseGet(() -> {
                    NotaEntrada nota = new NotaEntrada();
                    nota.setFornecedor(fornecedor);
                    nota.setFarmaceutico(farma);
                    nota.setNumeroNotaFiscal(numero);
                    nota.setSerie(serie);
                    nota.setDataEmissao(emissao);
                    nota.setDataRecebimento(recebimento);
                    nota.setValorTotal(valorTotal);
                    nota.setProcessoVinculado(processo);
                    nota.setAtesteTecnico(ateste);
                    nota.setCriadoEm(recebimento.atTime(9, 0));
                    NotaEntrada salva = notaEntradaRepository.save(nota);
                    log.info("Seeder SFAR: nota de entrada {} criada.", numero);
                    return salva;
                });
    }

    private void criarLoteSeAusente(
            String codigoProduto,
            NotaEntrada nota,
            Farmaceutico farma,
            String numeroLote,
            String fabricante,
            LocalDate fabricacao,
            LocalDate validade,
            int quantidade,
            BigDecimal valorUnitario,
            String localizacao,
            SituacaoLote situacaoDesejada,
            LocalDateTime dataMovimentacao) {
        Optional<Produto> prodOpt = produtoRepository.findByCodigo(codigoProduto);
        if (prodOpt.isEmpty()) {
            return;
        }
        Produto produto = prodOpt.get();
        if (loteRepository.existsByProdutoIdAndNumeroLoteIgnoreCase(produto.getId(), numeroLote)) {
            return;
        }

        Lote lote = Lote.criarNovo(
                produto, nota, numeroLote, fabricante, fabricacao, validade,
                quantidade, valorUnitario, localizacao, LocalDate.now());
        if (situacaoDesejada == SituacaoLote.QUARENTENA) {
            lote.setSituacao(SituacaoLote.QUARENTENA);
        }
        Lote salvo = loteRepository.save(lote);

        MovimentacaoEstoque mov = MovimentacaoEstoque.registrar(
                salvo,
                farma,
                TipoMovimentacao.ENTRADA_NOTA,
                quantidade,
                0,
                quantidade,
                "Entrada via Nota Fiscal " + nota.getNumeroNotaFiscal(),
                "Carga inicial de desenvolvimento SFAR",
                nota.getId(),
                dataMovimentacao);
        movimentacaoRepository.save(mov);
    }
}
