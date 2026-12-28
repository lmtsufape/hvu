package br.edu.ufape.hvu.sfar.solicitacao;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.Test;
import com.fasterxml.jackson.databind.ObjectMapper;
import br.edu.ufape.hvu.model.Medico;
import br.edu.ufape.hvu.sfar.estoque.domain.Lote;
import br.edu.ufape.hvu.sfar.farmaceutico.domain.Farmaceutico;
import br.edu.ufape.hvu.sfar.produto.domain.Produto;
import br.edu.ufape.hvu.sfar.shared.domain.SfarDomainException;
import br.edu.ufape.hvu.sfar.solicitacao.application.SolicitacaoMapper;
import br.edu.ufape.hvu.sfar.solicitacao.domain.DispensacaoItem;
import br.edu.ufape.hvu.sfar.solicitacao.domain.ItemSolicitacao;
import br.edu.ufape.hvu.sfar.solicitacao.domain.Solicitacao;
import br.edu.ufape.hvu.sfar.solicitacao.domain.StatusSolicitacao;

class SolicitacaoDomainTest {

    private Medico criarMedico() {
        Medico m = new Medico();
        m.setId(10L);
        m.setNome("Dr. Carlos");
        m.setCrmv("CRMV-PE 1234");
        m.setUserId("kc-medico-domain");
        return m;
    }

    private Farmaceutico criarFarmaceutico() {
        Farmaceutico f = new Farmaceutico();
        f.setId(20L);
        f.setNome("Dra. Fernanda");
        f.setCrf("CRF-PE 5678");
        f.setUserId("kc-farma-domain");
        return f;
    }

    private Produto criarProduto(boolean controlado) {
        Produto p = new Produto();
        p.setId(30L);
        p.setCodigo(controlado ? "CTR-01" : "MED-01");
        p.setNome(controlado ? "Tramadol 50mg" : "Dipirona 500mg");
        p.setCategoria("Medicamento");
        p.setUnidadeMedida("AMP");
        p.setControleEspecial(controlado);
        p.setExigeReceituario(controlado);
        p.setAtivo(true);
        return p;
    }

    private Lote criarLote(Produto produto) {
        Lote l = new Lote();
        l.setId(40L);
        l.setProduto(produto);
        l.setNumeroLote("LOT-DOM-01");
        return l;
    }

    @Test
    void deveExecutarCicloDeEstadosCompletoAteConclusaoComTimelineAuditavel() {
        LocalDateTime t0 = LocalDateTime.of(2026, 6, 15, 9, 0);
        Medico medico = criarMedico();
        Farmaceutico farma = criarFarmaceutico();
        Produto prod = criarProduto(false);
        Lote lote = criarLote(prod);

        Solicitacao sol = Solicitacao.abrirGeral(
                "SFAR-2026-0001", medico, null, "Uso clínico", false, null, false, null, t0);
        ItemSolicitacao item = ItemSolicitacao.criar(prod, 10, null);
        sol.adicionarItem(item);

        assertThat(sol.getStatus()).isEqualTo(StatusSolicitacao.ABERTA);
        assertThat(sol.getHistorico()).hasSize(1);

        // Não pode dispensar antes de iniciar análise
        item.registrarDispensacao(DispensacaoItem.criar(item, lote, farma, 4, null, t0.plusMinutes(10)));
        assertThatThrownBy(() -> sol.registrarDispensacaoELiberarRetirada(farma, "Sem analise", t0.plusDays(4), t0.plusMinutes(10)))
                .isInstanceOf(SfarDomainException.class)
                .hasMessageContaining("Inicie a análise");

        sol.iniciarAnalise(farma, "Iniciando conferência", t0.plusMinutes(15));
        assertThat(sol.getStatus()).isEqualTo(StatusSolicitacao.EM_ANALISE);

        // Dispensação parcial (4 de 10) encerra novas dispensações
        sol.registrarDispensacaoELiberarRetirada(farma, "Parcial", t0.plusDays(4), t0.plusMinutes(30));
        assertThat(sol.getStatus()).isEqualTo(StatusSolicitacao.ATENDIDA_PARCIALMENTE);

        // Segunda tentativa de disponibilizar retirada é bloqueada
        assertThatThrownBy(() -> sol.registrarDispensacaoELiberarRetirada(farma, "Segunda vez", t0.plusDays(4), t0.plusHours(1)))
                .isInstanceOf(SfarDomainException.class)
                .hasMessageContaining("já foi disponibilizada");

        // Prorrogação única permitida
        sol.prorrogarRetirada(farma, t0.plusDays(8), "Médico em plantão cirúrgico", t0.plusDays(1));
        assertThat(sol.getProrrogacoesRetirada()).isEqualTo(1);
        assertThatThrownBy(() -> sol.prorrogarRetirada(farma, t0.plusDays(12), "Segunda tentativa", t0.plusDays(2)))
                .isInstanceOf(SfarDomainException.class)
                .hasMessageContaining("já foi prorrogado");

        // Entrega já conclui solicitação geral; recebimento posterior registra aceite do médico sem erro
        sol.confirmarEntrega(farma, "Entregue no balcão", t0.plusDays(2));
        assertThat(sol.getStatus()).isEqualTo(StatusSolicitacao.CONCLUIDA);
        assertThat(sol.getEntregueEm()).isNotNull();

        sol.confirmarRecebimento(medico, "Recebido sem ressalvas", t0.plusDays(2).plusMinutes(5));
        assertThat(sol.getStatus()).isEqualTo(StatusSolicitacao.CONCLUIDA);
        assertThat(sol.getConfirmadoRecebimentoEm()).isNotNull();
        assertThat(sol.getHistorico()).hasSize(6);
    }

    @Test
    void deveAvancarKitCirurgicoParaAguardandoDevolucaoJaNaConfirmacaoDeEntrega() {
        LocalDateTime t0 = LocalDateTime.of(2026, 6, 15, 9, 0);
        Medico medico = criarMedico();
        Farmaceutico farma = criarFarmaceutico();
        Produto prod = criarProduto(false);
        Lote lote = criarLote(prod);

        Solicitacao kit = Solicitacao.abrirKitCirurgico(
                "SFAR-2026-0099", medico, null,
                t0.plusDays(2), t0.plusDays(1), false, null, "Kit teste", false, t0);
        ItemSolicitacao item = ItemSolicitacao.criar(prod, 4, null);
        kit.adicionarItem(item);
        kit.iniciarAnalise(farma, "Analisando kit", t0.plusMinutes(30));
        item.registrarDispensacao(DispensacaoItem.criar(item, lote, farma, 4, null, t0.plusHours(1)));
        kit.registrarDispensacaoELiberarRetirada(farma, "Kit pronto", t0.plusDays(4), t0.plusHours(1));

        LocalDateTime limiteDevolucao = t0.plusDays(2).withHour(16).withMinute(30);
        kit.confirmarEntrega(farma, "Entregue ao cirurgião", t0.plusDays(1), limiteDevolucao);

        assertThat(kit.getStatus()).isEqualTo(StatusSolicitacao.AGUARDANDO_DEVOLUCAO_KIT);
        assertThat(kit.getEntregueEm()).isNotNull();
        assertThat(kit.getDataLimiteDevolucaoKit()).isEqualTo(limiteDevolucao);

        // Recebimento posterior pelo médico apenas registra aceite sem perder status nem prazo
        kit.confirmarRecebimento(medico, "Recebido no centro cirúrgico", t0.plusDays(1).plusMinutes(10), limiteDevolucao);
        assertThat(kit.getStatus()).isEqualTo(StatusSolicitacao.AGUARDANDO_DEVOLUCAO_KIT);
        assertThat(kit.getConfirmadoRecebimentoEm()).isNotNull();
        assertThat(kit.getDataLimiteDevolucaoKit()).isEqualTo(limiteDevolucao);
    }

    @Test
    void deveBloquearCancelamentoPeloMedicoAposDispensacaoEValidarLimitesDeItem() {
        LocalDateTime t0 = LocalDateTime.of(2026, 6, 15, 10, 0);
        Medico medico = criarMedico();
        Farmaceutico farma = criarFarmaceutico();

        Produto prodControlado = criarProduto(true);
        Lote loteCtrl = criarLote(prodControlado);

        Solicitacao sol = Solicitacao.abrirGeral(
                "SFAR-2026-0002", medico, null, null, false, null, false, null, t0);
        ItemSolicitacao item = ItemSolicitacao.criar(prodControlado, 5, null);
        sol.adicionarItem(item);

        // Controlado exige receituário
        assertThatThrownBy(() -> DispensacaoItem.criar(item, loteCtrl, farma, 5, null, t0.plusMinutes(10)))
                .isInstanceOf(SfarDomainException.class)
                .hasMessageContaining("receituário");

        // Não pode dispensar acima da quantidade solicitada
        DispensacaoItem excedente = DispensacaoItem.criar(item, loteCtrl, farma, 6, "REC-01", t0.plusMinutes(15));
        assertThatThrownBy(() -> item.registrarDispensacao(excedente))
                .isInstanceOf(SfarDomainException.class)
                .hasMessageContaining("excede");

        sol.iniciarAnalise(farma, null, t0.plusMinutes(18));
        item.registrarDispensacao(DispensacaoItem.criar(item, loteCtrl, farma, 5, "REC-01", t0.plusMinutes(20)));
        sol.registrarDispensacaoELiberarRetirada(farma, null, t0.plusDays(4), t0.plusMinutes(20));

        // Médico não pode cancelar após dispensação
        assertThatThrownBy(() -> sol.cancelarPeloMedico(medico, "Desisti", t0.plusHours(1)))
                .isInstanceOf(SfarDomainException.class)
                .hasMessageContaining("após a dispensação");

        // Farmacêutico pode cancelar antes da entrega com indicação de estorno
        sol.cancelarPeloFarmaceutico(farma, "Erro de prescrição", true, t0.plusHours(2));
        assertThat(sol.getStatus()).isEqualTo(StatusSolicitacao.CANCELADA);
        assertThat(sol.getHistorico().get(sol.getHistorico().size() - 1).getDescricao())
                .contains("estornados ao estoque");
    }

    @Test
    void deveMarcarVencidaNaoRetiradaQuandoExpiradaESemEntrega() {
        LocalDateTime t0 = LocalDateTime.of(2026, 6, 15, 10, 0);
        Medico medico = criarMedico();
        Farmaceutico farma = criarFarmaceutico();

        Produto prod = criarProduto(false);
        Lote lote = criarLote(prod);
        Solicitacao sol = Solicitacao.abrirGeral(
                "SFAR-2026-0003", medico, null, null, false, null, false, null, t0);
        ItemSolicitacao item = ItemSolicitacao.criar(prod, 3, null);
        sol.adicionarItem(item);
        sol.iniciarAnalise(farma, null, t0.plusMinutes(5));
        item.registrarDispensacao(DispensacaoItem.criar(item, lote, farma, 3, null, t0.plusMinutes(10)));
        sol.registrarDispensacaoELiberarRetirada(farma, null, t0.plusDays(4), t0.plusMinutes(10));

        sol.marcarVencidaNaoRetirada(farma, t0.plusDays(5));
        assertThat(sol.getStatus()).isEqualTo(StatusSolicitacao.VENCIDA_NAO_RETIRADA);
    }

    @Test
    void mapperNaoDeveTrocarDataCriacaoPorDataHoraOcorrenciaEProdutoFracionavelAceitaDecimais() {
        LocalDateTime criacao = LocalDateTime.of(2026, 12, 28, 10, 30);
        LocalDateTime ocorrencia = LocalDateTime.of(2026, 12, 27, 22, 15);
        Medico medico = criarMedico();
        Produto prodFrac = criarProduto(false);
        prodFrac.setFracionavel(true);
        prodFrac.setConteudoPorUnidade(new BigDecimal("10"));
        prodFrac.setUnidadeConteudo("mL");

        Solicitacao geral = Solicitacao.abrirGeral(
                "SFAR-2026-0100", medico, null, "Obs", false, null, false, null, criacao);
        geral.setId(100L);
        ItemSolicitacao item = ItemSolicitacao.criar(prodFrac, new BigDecimal("5.5"), "Dose fracionada");
        item.setId(101L);
        geral.adicionarItem(item);

        SolicitacaoMapper mapper = new SolicitacaoMapper(new ObjectMapper());
        var dtoGeral = mapper.toDetalheResponse(
                geral, geral.getItens(), List.of(), List.of(), List.of(), List.of(), List.of(),
                false, Map.of(), Map.of());
        assertThat(dtoGeral.dataCriacao()).isEqualTo(criacao);
        assertThat(dtoGeral.dataHoraOcorrencia()).isNull();
        assertThat(dtoGeral.itens().get(0).unidadeMedida()).isEqualTo("mL");
        assertThat(dtoGeral.itens().get(0).quantidadeSolicitada()).isEqualByComparingTo("5.5");

        Solicitacao cont = Solicitacao.abrirContingencia(
                "SFAR-2026-0101", medico, null, null,
                "Urgência assistencial", "Choque", criacao.plusHours(48), null,
                false, criacao, ocorrencia, medico, null);
        cont.setId(102L);
        var dtoCont = mapper.toDetalheResponse(
                cont, cont.getItens(), List.of(), List.of(), List.of(), List.of(), List.of(),
                false, Map.of(), Map.of());
        assertThat(dtoCont.dataCriacao()).isEqualTo(criacao);
        assertThat(dtoCont.dataHoraOcorrencia()).isEqualTo(ocorrencia);
    }

    @Test
    void registrarDevolucaoPeloMedicoDeveMarcarConfirmacaoDeRecebimentoQuandoAusente() {
        LocalDateTime t0 = LocalDateTime.of(2026, 12, 28, 9, 0);
        Medico medico = criarMedico();
        Farmaceutico farma = criarFarmaceutico();
        Produto prod = criarProduto(false);
        Lote lote = criarLote(prod);

        Solicitacao kit = Solicitacao.abrirKitCirurgico(
                "SFAR-2026-0200", medico, null,
                t0.plusDays(2), t0.plusDays(1), false, null, null, false, t0);
        ItemSolicitacao item = ItemSolicitacao.criar(prod, 2, null);
        kit.adicionarItem(item);
        kit.iniciarAnalise(farma, null, t0.plusMinutes(10));
        item.registrarDispensacao(DispensacaoItem.criar(item, lote, farma, 2, null, t0.plusMinutes(20)));
        kit.registrarDispensacaoELiberarRetirada(farma, null, t0.plusDays(4), t0.plusMinutes(20));
        kit.confirmarEntrega(farma, "Entregue", t0.plusHours(1), t0.plusDays(2));

        assertThat(kit.getConfirmadoRecebimentoEm()).isNull();
        kit.registrarDevolucaoPeloMedico(medico, "SOBRA_KIT_CIRURGICO", "Sobras devolvidas", null, t0.plusDays(1));
        assertThat(kit.getStatus()).isEqualTo(StatusSolicitacao.CONFERENCIA_KIT);
        assertThat(kit.getConfirmadoRecebimentoEm()).isEqualTo(t0.plusDays(1));
    }
}
