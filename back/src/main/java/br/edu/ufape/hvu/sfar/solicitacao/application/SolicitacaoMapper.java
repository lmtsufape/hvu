package br.edu.ufape.hvu.sfar.solicitacao.application;

import java.math.BigDecimal;
import java.util.Collections;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Component;
import br.edu.ufape.hvu.model.Animal;
import br.edu.ufape.hvu.sfar.shared.integration.AnimalResumoSfar;
import br.edu.ufape.hvu.sfar.solicitacao.domain.ConferenciaDevolucaoItem;
import br.edu.ufape.hvu.sfar.solicitacao.domain.DevolucaoItemMedico;
import br.edu.ufape.hvu.sfar.solicitacao.domain.DispensacaoItem;
import br.edu.ufape.hvu.sfar.solicitacao.domain.HistoricoSolicitacao;
import br.edu.ufape.hvu.sfar.solicitacao.domain.ItemSolicitacao;
import br.edu.ufape.hvu.sfar.solicitacao.domain.ReservaKitItem;
import br.edu.ufape.hvu.sfar.solicitacao.domain.Solicitacao;
import br.edu.ufape.hvu.sfar.solicitacao.dto.ConferenciaDevolucaoItemResponse;
import br.edu.ufape.hvu.sfar.solicitacao.dto.DevolucaoItemMedicoResponse;
import br.edu.ufape.hvu.sfar.solicitacao.dto.DispensacaoItemResponse;
import br.edu.ufape.hvu.sfar.solicitacao.dto.HistoricoSolicitacaoItemResponse;
import br.edu.ufape.hvu.sfar.solicitacao.dto.ItemSolicitacaoDetalheResponse;
import br.edu.ufape.hvu.sfar.solicitacao.dto.PacienteAvulsoDados;
import br.edu.ufape.hvu.sfar.solicitacao.dto.ReservaKitItemResponse;
import br.edu.ufape.hvu.sfar.solicitacao.dto.SolicitacaoDetalheResponse;
import lombok.RequiredArgsConstructor;

@Component
@RequiredArgsConstructor
public class SolicitacaoMapper {

    private static final Logger log = LoggerFactory.getLogger(SolicitacaoMapper.class);
    public static final double FATOR_ALERTA_RESERVA_PESSOAL = 1.5;
    public static final int DIFERENCA_MINIMA_ALERTA_RESERVA = 2;

    private final ObjectMapper objectMapper;

    public SolicitacaoDetalheResponse toDetalheResponse(
            Solicitacao sol,
            List<ItemSolicitacao> itens,
            List<DispensacaoItem> dispensacoes,
            List<ReservaKitItem> reservas,
            List<DevolucaoItemMedico> devolucoesInformadas,
            List<ConferenciaDevolucaoItem> conferencias,
            List<HistoricoSolicitacao> historico,
            boolean visaoFarmaceutico,
            Map<Long, BigDecimal> saldoDisponivelPorProduto,
            Map<Long, Double> mediaHistoricaPorProduto) {

        Map<Long, List<DispensacaoItem>> dispPorItem = dispensacoes.stream()
                .collect(Collectors.groupingBy(d -> d.getItemSolicitacao().getId()));
        Map<Long, List<ReservaKitItem>> reservasPorItem = reservas.stream()
                .collect(Collectors.groupingBy(r -> r.getItemSolicitacao().getId()));

        List<ItemSolicitacaoDetalheResponse> itensDto = itens.stream()
                .map(item -> {
                    long produtoId = item.getProduto().getId();
                    List<DispensacaoItemResponse> disps = dispPorItem
                            .getOrDefault(item.getId(), Collections.emptyList())
                            .stream()
                            .map(this::toDispensacaoResponse)
                            .toList();

                    List<ReservaKitItem> itemReservas = reservasPorItem.getOrDefault(item.getId(), Collections.emptyList());
                    BigDecimal qtdReservadaAtiva = itemReservas.stream()
                            .filter(ReservaKitItem::isAtiva)
                            .map(ReservaKitItem::getQuantidadeReservada)
                            .reduce(BigDecimal.ZERO, BigDecimal::add);
                    List<ReservaKitItemResponse> reservasDto = visaoFarmaceutico
                            ? itemReservas.stream().map(this::toReservaResponse).toList()
                            : Collections.emptyList();

                    BigDecimal saldoEstoque = visaoFarmaceutico
                            ? saldoDisponivelPorProduto.getOrDefault(produtoId, BigDecimal.ZERO)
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
                            item.getProduto().getUnidadeConsumo(),
                            item.getProduto().isControleEspecial(),
                            item.getProduto().isExigeReceituario(),
                            item.getQuantidadeSolicitada(),
                            item.getQuantidadeDispensada(),
                            item.getQuantidadeRestante(),
                            item.getQuantidadeDevolvida(),
                            item.getQuantidadeDescartada(),
                            qtdReservadaAtiva,
                            item.getObservacao(),
                            saldoEstoque,
                            mediaHistorica != null ? Math.round(mediaHistorica * 10.0) / 10.0 : null,
                            acimaMedia,
                            disps,
                            reservasDto,
                            item.getProduto().isFracionavel(),
                            item.getProduto().getConteudoPorUnidade(),
                            item.getProduto().getUnidadeConteudo()
                    );
                })
                .toList();

        List<DevolucaoItemMedicoResponse> devolucoesDto = devolucoesInformadas.stream()
                .map(d -> new DevolucaoItemMedicoResponse(
                        d.getId(),
                        d.getItemSolicitacao().getId(),
                        d.getItemSolicitacao().getProduto().getCodigo(),
                        d.getItemSolicitacao().getProduto().getNome(),
                        d.getLote().getId(),
                        d.getLote().getNumeroLote(),
                        d.getLote().getDataValidade(),
                        d.getQuantidadeInformada(),
                        d.getObservacao(),
                        d.isConferido(),
                        d.getLote().getUnidadeConsumo()
                ))
                .toList();

        List<ConferenciaDevolucaoItemResponse> conferenciasDto = conferencias.stream()
                .map(c -> new ConferenciaDevolucaoItemResponse(
                        c.getId(),
                        c.getItemSolicitacao().getId(),
                        c.getItemSolicitacao().getProduto().getCodigo(),
                        c.getItemSolicitacao().getProduto().getNome(),
                        c.getLote().getId(),
                        c.getLote().getNumeroLote(),
                        c.getLote().getDataValidade(),
                        c.getDestinacao(),
                        c.getQuantidade(),
                        c.getNumeroReceituario(),
                        c.getJustificativa(),
                        c.isReintegradoAoEstoque(),
                        c.isRegularizadoNoPrazo(),
                        c.getObservacao(),
                        c.getFarmaceutico().getNome(),
                        c.getDataRegistro(),
                        c.getLote().getUnidadeConsumo()
                ))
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
                sol.getMotivoContingencia(),
                sol.getJustificativaContingencia(),
                sol.getPrazoRegularizacaoContingencia(),
                sol.isContingenciaRegularizada(),
                sol.getContingenciaRegularizadaEm(),
                sol.getObservacaoRegularizacao(),
                sol.getDataHoraOcorrencia(),
                sol.getDataCriacao(),
                sol.getDataProcedimento(),
                sol.getPrazoMontagem(),
                sol.isUrgenciaKit(),
                sol.getJustificativaUrgenciaKit(),
                sol.isUrgenciaKitAutorizada(),
                sol.getDataLimiteRetirada(),
                sol.getDataLimiteDevolucaoKit(),
                sol.getJustificativaDevolucaoExcepcional(),
                sol.getDataDevolucaoMedico(),
                sol.getTipoDevolucao(),
                sol.getMotivoDevolucao(),
                sol.getObservacoesDevolucao(),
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
                sol.getSetor(),
                sol.getFarmaceutico() != null ? sol.getFarmaceutico().getNome() : null,
                sol.getFarmaceutico() != null ? sol.getFarmaceutico().getCrf() : null,
                toAnimalResumo(sol.getAnimal()),
                sol.getPacienteAvulso(),
                parsePacienteAvulsoDados(sol.getPacienteAvulsoDados()),
                sol.getObservacoesMedico(),
                sol.getObservacoesFarmaceutico(),
                sol.getMotivoCancelamento(),
                itensDto,
                devolucoesDto,
                conferenciasDto,
                historicoDto
        );
    }

    public boolean isAcimaMediaHistorica(int quantidadeSolicitada, Double mediaHistorica) {
        return isAcimaMediaHistorica(BigDecimal.valueOf(quantidadeSolicitada), mediaHistorica);
    }

    public boolean isAcimaMediaHistorica(BigDecimal quantidadeSolicitada, Double mediaHistorica) {
        if (quantidadeSolicitada == null || mediaHistorica == null || mediaHistorica <= 0) {
            return false;
        }
        double qtd = quantidadeSolicitada.doubleValue();
        return qtd > mediaHistorica * FATOR_ALERTA_RESERVA_PESSOAL
                && (qtd - mediaHistorica) >= DIFERENCA_MINIMA_ALERTA_RESERVA;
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
                disp.isEstornada(),
                disp.getLote().getConteudoPorUnidade(),
                disp.getLote().getUnidadeConteudo()
        );
    }

    private ReservaKitItemResponse toReservaResponse(ReservaKitItem r) {
        return new ReservaKitItemResponse(
                r.getId(),
                r.getLote().getId(),
                r.getLote().getNumeroLote(),
                r.getLote().getDataValidade(),
                r.getQuantidadeReservada(),
                r.isAtiva(),
                r.getDataReserva(),
                r.getLiberadaEm(),
                r.getFarmaceutico().getNome()
        );
    }

    private PacienteAvulsoDados parsePacienteAvulsoDados(String json) {
        if (json == null || json.isBlank()) {
            return null;
        }
        try {
            return objectMapper.readValue(json, PacienteAvulsoDados.class);
        } catch (Exception ex) {
            log.warn("Falha ao desserializar paciente_avulso_dados: {}", ex.getMessage());
            return null;
        }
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
                racaNome,
                animal.getPeso() > 0 ? animal.getPeso() : null,
                animal.getSexo(),
                animal.getDataNascimento(),
                animal.isCastrado(),
                animal.getAlergias(),
                animal.getTipo() != null ? animal.getTipo().name() : null,
                animal.getOrigemAnimal() != null ? animal.getOrigemAnimal().name() : null
        );
    }
}
