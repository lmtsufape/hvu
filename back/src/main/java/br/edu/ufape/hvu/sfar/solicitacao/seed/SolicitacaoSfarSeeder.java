package br.edu.ufape.hvu.sfar.solicitacao.seed;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.context.annotation.Profile;
import org.springframework.core.annotation.Order;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;
import br.edu.ufape.hvu.model.Medico;
import br.edu.ufape.hvu.sfar.farmaceutico.domain.Farmaceutico;
import br.edu.ufape.hvu.sfar.farmaceutico.domain.FarmaceuticoRepository;
import br.edu.ufape.hvu.sfar.farmaceutico.seed.FarmaceuticoSfarSeeder;
import br.edu.ufape.hvu.sfar.produto.domain.Produto;
import br.edu.ufape.hvu.sfar.produto.domain.ProdutoRepository;
import br.edu.ufape.hvu.sfar.shared.domain.PrazoUtilCalculator;
import br.edu.ufape.hvu.sfar.shared.integration.MedicoLookupPort;
import br.edu.ufape.hvu.sfar.shared.integration.MedicoResumoSfar;
import br.edu.ufape.hvu.sfar.shared.seed.SfarSeeder;
import br.edu.ufape.hvu.sfar.solicitacao.domain.ItemSolicitacao;
import br.edu.ufape.hvu.sfar.solicitacao.domain.ModeloKit;
import br.edu.ufape.hvu.sfar.solicitacao.domain.ModeloKitItem;
import br.edu.ufape.hvu.sfar.solicitacao.domain.ModeloKitRepository;
import br.edu.ufape.hvu.sfar.solicitacao.domain.Solicitacao;
import br.edu.ufape.hvu.sfar.solicitacao.domain.SolicitacaoRepository;
import lombok.RequiredArgsConstructor;

@Component
@Order(50)
@Profile({ "dev", "docker" })
@ConditionalOnProperty(name = "sfar.seed.enabled", havingValue = "true", matchIfMissing = false)
@RequiredArgsConstructor
public class SolicitacaoSfarSeeder implements SfarSeeder {

    private static final Logger log = LoggerFactory.getLogger(SolicitacaoSfarSeeder.class);

    private final SolicitacaoRepository solicitacaoRepository;
    private final ModeloKitRepository modeloKitRepository;
    private final ProdutoRepository produtoRepository;
    private final FarmaceuticoRepository farmaceuticoRepository;
    private final MedicoLookupPort medicoLookupPort;
    private final PrazoUtilCalculator prazoUtilCalculator;

    @Override
    public String nome() {
        return "solicitacao";
    }

    @Override
    @Transactional
    public void seed() {
        List<MedicoResumoSfar> medicos = medicoLookupPort.listarTodos();
        if (medicos.isEmpty()) {
            return;
        }
        Optional<Medico> medicoOpt = medicoLookupPort.buscarEntidadePorUserId(medicos.get(0).userId());
        Optional<Farmaceutico> farmaOpt = farmaceuticoRepository.findByUserId(FarmaceuticoSfarSeeder.DEV_KEYCLOAK_USER_ID);
        Optional<Produto> prod1Opt = produtoRepository.findByCodigo("MED-001");
        Optional<Produto> prod2Opt = produtoRepository.findByCodigo("MAT-001");
        if (medicoOpt.isEmpty() || farmaOpt.isEmpty() || prod1Opt.isEmpty() || prod2Opt.isEmpty()) {
            return;
        }

        Medico medico = medicoOpt.get();
        Farmaceutico farma = farmaOpt.get();
        LocalDateTime agora = LocalDateTime.now();

        if (!solicitacaoRepository.existsByNumeroProtocolo("SFAR-SEED-0001")) {
            Solicitacao aberta = Solicitacao.abrirGeral(
                    "SFAR-SEED-0001",
                    medico,
                    null,
                    "Medicação para atendimento ambulatorial da manhã.",
                    false,
                    null,
                    false,
                    null,
                    agora.minusHours(3));
            aberta.definirSetor("Ambulatório");
            aberta.adicionarItem(ItemSolicitacao.criar(prod1Opt.get(), 4, "Uso clínico"));
            aberta.adicionarItem(ItemSolicitacao.criar(prod2Opt.get(), 10, null));
            solicitacaoRepository.save(aberta);
            log.info("Seeder SFAR: solicitação SFAR-SEED-0001 (ABERTA) criada.");
        }

        if (!solicitacaoRepository.existsByNumeroProtocolo("SFAR-SEED-0002")) {
            Solicitacao emAnalise = Solicitacao.abrirGeral(
                    "SFAR-SEED-0002",
                    medico,
                    null,
                    "Reposição de insumos para consultório.",
                    false,
                    null,
                    false,
                    null,
                    agora.minusDays(1));
            emAnalise.definirSetor("Clínica Médica de Pequenos Animais");
            emAnalise.adicionarItem(ItemSolicitacao.criar(prod2Opt.get(), 15, null));
            emAnalise.iniciarAnalise(farma, "Verificando disponibilidade em estoque.", agora.minusHours(2));
            solicitacaoRepository.save(emAnalise);
            log.info("Seeder SFAR: solicitação SFAR-SEED-0002 (EM_ANALISE) criada.");
        }

        if (!solicitacaoRepository.existsByNumeroProtocolo("SFAR-SEED-0003")) {
            Solicitacao concluida = Solicitacao.abrirGeral(
                    "SFAR-SEED-0003",
                    medico,
                    null,
                    "Atendimento clínico concluído.",
                    false,
                    null,
                    false,
                    null,
                    agora.minusDays(3));
            concluida.definirSetor("Centro Cirúrgico");
            ItemSolicitacao item = ItemSolicitacao.criar(prod1Opt.get(), 2, null);
            item.setQuantidadeDispensada(java.math.BigDecimal.valueOf(2));
            concluida.adicionarItem(item);
            concluida.iniciarAnalise(farma, "Análise concluída.", agora.minusDays(2).minusHours(1));
            concluida.registrarDispensacaoELiberarRetirada(
                    farma,
                    "Dispensação concluída no balcão.",
                    prazoUtilCalculator.calcularPrazoRetirada(agora.minusDays(3)),
                    agora.minusDays(2));
            concluida.confirmarEntrega(farma, "Entregue ao solicitante", agora.minusDays(2).plusHours(2));
            concluida.confirmarRecebimento(medico, "Conferido", agora.minusDays(2).plusHours(3));
            solicitacaoRepository.save(concluida);
            log.info("Seeder SFAR: solicitação SFAR-SEED-0003 (CONCLUIDA) criada.");
        }

        if (!modeloKitRepository.existsByNomeIgnoreCase("Kit Cirúrgico Básico — Castração")) {
            ModeloKit kitBasico = new ModeloKit();
            kitBasico.setNome("Kit Cirúrgico Básico — Castração");
            kitBasico.setDescricao("Conjunto padronizado de insumos e medicações para procedimento eletivo.");
            kitBasico.setAtivo(true);
            kitBasico.setCriadoEm(agora);
            kitBasico.substituirItens(List.of(
                    ModeloKitItem.criar(prod1Opt.get(), 2, "Pós-operatório"),
                    ModeloKitItem.criar(prod2Opt.get(), 10, "Paramentação e acesso")
            ));
            modeloKitRepository.save(kitBasico);
            log.info("Seeder SFAR: modelo de kit cirúrgico básico criado.");
        }
    }
}
