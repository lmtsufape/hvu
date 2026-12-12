package br.edu.ufape.hvu.sfar.solicitacao.application;

import java.util.Collections;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;
import org.springframework.stereotype.Component;
import br.edu.ufape.hvu.model.Animal;
import br.edu.ufape.hvu.sfar.shared.integration.AnimalResumoSfar;
import br.edu.ufape.hvu.sfar.solicitacao.domain.DispensacaoItem;
import br.edu.ufape.hvu.sfar.solicitacao.domain.HistoricoSolicitacao;
import br.edu.ufape.hvu.sfar.solicitacao.domain.ItemSolicitacao;
import br.edu.ufape.hvu.sfar.solicitacao.domain.Solicitacao;
import br.edu.ufape.hvu.sfar.solicitacao.dto.DispensacaoItemResponse;
import br.edu.ufape.hvu.sfar.solicitacao.dto.HistoricoSolicitacaoItemResponse;
import br.edu.ufape.hvu.sfar.solicitacao.dto.ItemSolicitacaoDetalheResponse;
import br.edu.ufape.hvu.sfar.solicitacao.dto.SolicitacaoDetalheResponse;

@Component
public class SolicitacaoMapper {

    public static final double FATOR_ALERTA_RESERVA_PESSOAL = 1.5;
    public static final int DIFERENCA_MINIMA_ALERTA_RESERVA = 2;

    public SolicitacaoDetalheResponse toDetalheResponse(
            Solicitacao sol,
            List<ItemSolicitacao> itens,
            List<DispensacaoItem> dispensacoes,
            List<HistoricoSolicitacao> historico,
            boolean visaoFarmaceutico,
            Map<Long, Integer> saldoDisponivelPorProduto,
            Map<Long, Double> mediaHistoricaPorProduto) {

        Map<Long, List<DispensacaoItem>> dispPorItem = dispensacoes.stream()
                .collect(Collectors.groupingBy(d -> d.getItemSolicitacao().getId()));

        List<ItemSolicitacaoDetalheResponse> itensDto = itens.stream()
                .map(item -> {
                    long produtoId = item.getProduto().getId();
                    List<DispensacaoItemResponse> disps = dispPorItem
                            .getOrDefault(item.getId(), Collections.emptyList())
                            .stream()
                            .map(this::toDispensacaoResponse)
                            .toList();

                    Integer saldoEstoque = visaoFarmaceutico
                            ? saldoDisponivelPorProduto.getOrDefault(produtoId, 0)
                            : null;
                    Double mediaHistorica = visaoFarmaceutico
                            ? mediaHistoricaPorProduto.get(produtoId)
                            : null;
                    boolean acimaMedia = visaoFarmaceutico && isAcimaMediaHistorica(
                            item.getQuantidadeSolicitada(), mediaHistorica);

                    return new ItemSolicitacaoDetalheResponse(
                            item.getId(),
                            produtoId,
                            item.getProduto().getCodigo(),
                            item.getProduto().getNome(),
                            item.getProduto().getUnidadeMedida(),
                            item.getProduto().isControleEspecial(),
                            item.getProduto().isExigeReceituario(),
                            item.getQuantidadeSolicitada(),
                            item.getQuantidadeDispensada(),
                            item.getQuantidadeRestante(),
                            item.getObservacao(),
                            saldoEstoque,
                            mediaHistorica != null ? Math.round(mediaHistorica * 10.0) / 10.0 : null,
                            acimaMedia,
                            disps
                    );
                })
                .toList();

        List<HistoricoSolicitacaoItemResponse> historicoDto = historico.stream()
                .map(h -> new HistoricoSolicitacaoItemResponse(
                        h.getId(),
                        h.getDataHora(),
                        h.getStatusAnterior(),
                        h.getStatusNovo(),
                        h.getUsuario().getNome(),
                        h.getDescricao()
                ))
                .toList();

        boolean podeProrrogar = visaoFarmaceutico
                && sol.getStatus().isAguardandoRetirada()
                && sol.getEntregueEm() == null
                && sol.getProrrogacoesRetirada() < Solicitacao.MAX_PRORROGACOES_RETIRADA;

        return new SolicitacaoDetalheResponse(
                sol.getId(),
                sol.getNumeroProtocolo(),
                sol.getCategoria(),
                sol.getStatus(),
                sol.isContingencia(),
                sol.getJustificativaContingencia(),
                sol.getPrazoRegularizacaoContingencia(),
                sol.getDataCriacao(),
                sol.getDataProcedimento(),
                sol.getPrazoMontagem(),
                sol.getDataLimiteRetirada(),
                sol.getDataLimiteDevolucaoKit(),
                sol.getProrrogacoesRetirada(),
                podeProrrogar,
                sol.getJustificativaProrrogacao(),
                sol.getEntregueEm(),
                sol.getConfirmadoRecebimentoEm(),
                sol.isForaExpediente(),
                sol.getJustificativaForaExpediente(),
                visaoFarmaceutico && sol.isAlertaReservaPessoal(),
                sol.getJustificativaReservaPessoal(),
                sol.getMedico().getId(),
                sol.getMedico().getNome(),
                sol.getMedico().getCrmv(),
                sol.getFarmaceutico() != null ? sol.getFarmaceutico().getNome() : null,
                sol.getFarmaceutico() != null ? sol.getFarmaceutico().getCrf() : null,
                toAnimalResumo(sol.getAnimal()),
                sol.getObservacoesMedico(),
                sol.getObservacoesFarmaceutico(),
                sol.getMotivoCancelamento(),
                itensDto,
                historicoDto
        );
    }

    public boolean isAcimaMediaHistorica(int quantidadeSolicitada, Double mediaHistorica) {
        if (mediaHistorica == null || mediaHistorica <= 0) {
            return false;
        }
        return quantidadeSolicitada > mediaHistorica * FATOR_ALERTA_RESERVA_PESSOAL
                && (quantidadeSolicitada - mediaHistorica) >= DIFERENCA_MINIMA_ALERTA_RESERVA;
    }

    private DispensacaoItemResponse toDispensacaoResponse(DispensacaoItem disp) {
        return new DispensacaoItemResponse(
                disp.getId(),
                disp.getLote().getId(),
                disp.getLote().getNumeroLote(),
                disp.getLote().getDataValidade(),
                disp.getQuantidadeDispensada(),
                disp.getDataDispensacao(),
                disp.getNumeroReceituario(),
                disp.getFarmaceutico().getNome(),
                disp.isEstornada()
        );
    }

    private AnimalResumoSfar toAnimalResumo(Animal animal) {
        if (animal == null) {
            return null;
        }
        String racaNome = animal.getRaca() != null ? animal.getRaca().getNome() : null;
        String especieNome = animal.getRaca() != null && animal.getRaca().getEspecie() != null
                ? animal.getRaca().getEspecie().getNome()
                : null;
        return new AnimalResumoSfar(
                animal.getId(),
                animal.getNome(),
                animal.getCodigoProntuario(),
                especieNome,
                racaNome
        );
    }
}
