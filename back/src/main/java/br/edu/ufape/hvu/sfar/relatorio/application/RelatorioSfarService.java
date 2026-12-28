package br.edu.ufape.hvu.sfar.relatorio.application;

import java.math.BigDecimal;
import java.time.DayOfWeek;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.time.temporal.TemporalAdjusters;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.TreeMap;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import br.edu.ufape.hvu.sfar.estoque.domain.MovimentacaoEstoque;
import br.edu.ufape.hvu.sfar.estoque.domain.TipoMovimentacao;
import br.edu.ufape.hvu.sfar.relatorio.dto.RelatorioControladosResponse;
import br.edu.ufape.hvu.sfar.relatorio.dto.RelatorioDevolucaoItemResponse;
import br.edu.ufape.hvu.sfar.relatorio.dto.RelatorioMovimentacaoItemResponse;
import br.edu.ufape.hvu.sfar.relatorio.dto.RelatorioSolicitacoesResponse;
import br.edu.ufape.hvu.sfar.shared.domain.SfarDomainException;
import br.edu.ufape.hvu.sfar.solicitacao.domain.CategoriaSolicitacao;
import br.edu.ufape.hvu.sfar.solicitacao.domain.ConferenciaDevolucaoItem;
import br.edu.ufape.hvu.sfar.solicitacao.domain.DestinacaoItem;
import br.edu.ufape.hvu.sfar.solicitacao.domain.DispensacaoItem;
import br.edu.ufape.hvu.sfar.solicitacao.domain.StatusSolicitacao;
import jakarta.persistence.EntityManager;
import jakarta.persistence.PersistenceContext;

@Service
public class RelatorioSfarService {

    private static final DateTimeFormatter SEMANA_FMT = DateTimeFormatter.ofPattern("dd/MM");

    @PersistenceContext
    private EntityManager entityManager;

    @Transactional(readOnly = true)
    public RelatorioSolicitacoesResponse gerarRelatorioSolicitacoes(
            LocalDate dataInicio,
            LocalDate dataFim,
            CategoriaSolicitacao categoria,
            StatusSolicitacao status,
            Long medicoId,
            String setor,
            Boolean somenteContingencia) {
        validarPeriodo(dataInicio, dataFim);
        LocalDateTime inicio = dataInicio != null ? dataInicio.atStartOfDay() : null;
        LocalDateTime fim = dataFim != null ? dataFim.atTime(23, 59, 59) : null;
        boolean filtroCont = Boolean.TRUE.equals(somenteContingencia);
        String setorNorm = (setor == null || setor.isBlank()) ? "" : setor.trim().toLowerCase(Locale.ROOT);

        List<RelatorioSolicitacoesResponse.SolicitacaoRelatorioRow> rows = entityManager.createQuery("""
                SELECT new br.edu.ufape.hvu.sfar.relatorio.dto.RelatorioSolicitacoesResponse$SolicitacaoRelatorioRow(
                    s.id,
                    s.numeroProtocolo,
                    s.dataCriacao,
                    s.categoria,
                    s.status,
                    s.contingencia,
                    s.contingenciaRegularizada,
                    s.prazoRegularizacaoContingencia,
                    m.nome,
                    m.crmv,
                    s.setor,
                    COALESCE(a.nome, s.pacienteAvulso),
                    a.codigoProntuario,
                    (SELECT COUNT(i.id) FROM ItemSolicitacao i WHERE i.solicitacao.id = s.id)
                )
                FROM Solicitacao s
                JOIN s.medico m
                LEFT JOIN s.animal a
                WHERE m.id = COALESCE(:medicoId, m.id)
                  AND s.categoria = COALESCE(:categoria, s.categoria)
                  AND s.status = COALESCE(:status, s.status)
                  AND (:setorNorm = '' OR LOWER(COALESCE(s.setor, '')) = :setorNorm)
                  AND (:filtroCont = false OR s.contingencia = true)
                  AND (CAST(:inicio AS timestamp) IS NULL OR s.dataCriacao >= :inicio)
                  AND (CAST(:fim AS timestamp) IS NULL OR s.dataCriacao <= :fim)
                ORDER BY s.dataCriacao DESC, s.id DESC
                """, RelatorioSolicitacoesResponse.SolicitacaoRelatorioRow.class)
                .setParameter("medicoId", medicoId)
                .setParameter("categoria", categoria)
                .setParameter("status", status)
                .setParameter("setorNorm", setorNorm)
                .setParameter("filtroCont", filtroCont)
                .setParameter("inicio", inicio)
                .setParameter("fim", fim)
                .getResultList();

        long total = rows.size();
        long aRegularizar = 0;
        long suspensas = 0;
        long naoRetiradas = 0;

        Map<LocalDate, long[]> porSemana = new TreeMap<>();
        for (var r : rows) {
            boolean ativa = r.status() != StatusSolicitacao.CANCELADA
                    && r.status() != StatusSolicitacao.VENCIDA_NAO_RETIRADA;
            // Contingência nunca gera suspensão para o médico: todas as pendentes aguardam comprovação da farmácia
            if (r.contingencia() && !r.contingenciaRegularizada() && ativa) {
                aRegularizar++;
            }
            if (r.status() == StatusSolicitacao.VENCIDA_NAO_RETIRADA) {
                naoRetiradas++;
            }

            LocalDate segunda = r.dataCriacao().toLocalDate().with(TemporalAdjusters.previousOrSame(DayOfWeek.MONDAY));
            long[] bucket = porSemana.computeIfAbsent(segunda, k -> new long[2]);
            if (r.contingencia()) {
                bucket[1]++;
            } else {
                bucket[0]++;
            }
        }

        List<RelatorioSolicitacoesResponse.SerieSemanalItem> serieSemanal = porSemana.entrySet().stream()
                .map(e -> new RelatorioSolicitacoesResponse.SerieSemanalItem(
                        "Sem " + e.getKey().format(SEMANA_FMT),
                        e.getValue()[0],
                        e.getValue()[1]))
                .toList();

        List<Object[]> topRaw = entityManager.createQuery("""
                SELECT p.id, p.codigo, p.nome, SUM(i.quantidadeSolicitada), SUM(i.quantidadeDispensada),
                       CASE WHEN p.fracionavel = true AND p.unidadeConteudo IS NOT NULL THEN p.unidadeConteudo ELSE p.unidadeMedida END
                FROM ItemSolicitacao i
                JOIN i.produto p
                JOIN i.solicitacao s
                WHERE s.medico.id = COALESCE(:medicoId, s.medico.id)
                  AND s.categoria = COALESCE(:categoria, s.categoria)
                  AND s.status = COALESCE(:status, s.status)
                  AND (:setorNorm = '' OR LOWER(COALESCE(s.setor, '')) = :setorNorm)
                  AND (:filtroCont = false OR s.contingencia = true)
                  AND (CAST(:inicio AS timestamp) IS NULL OR s.dataCriacao >= :inicio)
                  AND (CAST(:fim AS timestamp) IS NULL OR s.dataCriacao <= :fim)
                GROUP BY p.id, p.codigo, p.nome, p.fracionavel, p.unidadeConteudo, p.unidadeMedida
                ORDER BY SUM(i.quantidadeSolicitada) DESC, p.nome ASC
                """, Object[].class)
                .setParameter("medicoId", medicoId)
                .setParameter("categoria", categoria)
                .setParameter("status", status)
                .setParameter("setorNorm", setorNorm)
                .setParameter("filtroCont", filtroCont)
                .setParameter("inicio", inicio)
                .setParameter("fim", fim)
                .setMaxResults(8)
                .getResultList();

        List<RelatorioSolicitacoesResponse.TopItemSolicitado> topItens = topRaw.stream()
                .map(r -> new RelatorioSolicitacoesResponse.TopItemSolicitado(
                        ((Number) r[0]).longValue(),
                        (String) r[1],
                        (String) r[2],
                        toBigDecimal(r[3]),
                        toBigDecimal(r[4]),
                        (String) r[5]))
                .toList();

        Long totalDevolucoes = entityManager.createQuery("""
                SELECT COUNT(c.id)
                FROM ConferenciaDevolucaoItem c
                WHERE (CAST(:inicio AS timestamp) IS NULL OR c.dataRegistro >= :inicio)
                  AND (CAST(:fim AS timestamp) IS NULL OR c.dataRegistro <= :fim)
                """, Long.class)
                .setParameter("inicio", inicio)
                .setParameter("fim", fim)
                .getSingleResult();

        Long totalMovs = entityManager.createQuery("""
                SELECT COUNT(m.id)
                FROM MovimentacaoEstoque m
                WHERE (CAST(:inicio AS timestamp) IS NULL OR m.dataHora >= :inicio)
                  AND (CAST(:fim AS timestamp) IS NULL OR m.dataHora <= :fim)
                """, Long.class)
                .setParameter("inicio", inicio)
                .setParameter("fim", fim)
                .getSingleResult();

        return new RelatorioSolicitacoesResponse(
                total,
                aRegularizar,
                suspensas,
                naoRetiradas,
                totalDevolucoes != null ? totalDevolucoes : 0L,
                totalMovs != null ? totalMovs : 0L,
                serieSemanal,
                topItens,
                rows
        );
    }

    @Transactional(readOnly = true)
    public List<RelatorioMovimentacaoItemResponse> gerarRelatorioMovimentacoes(
            LocalDate dataInicio,
            LocalDate dataFim,
            TipoMovimentacao tipoMovimentacao,
            Long produtoId) {
        validarPeriodo(dataInicio, dataFim);
        LocalDateTime inicio = dataInicio != null ? dataInicio.atStartOfDay() : null;
        LocalDateTime fim = dataFim != null ? dataFim.atTime(23, 59, 59) : null;

        return entityManager.createQuery("""
                SELECT new br.edu.ufape.hvu.sfar.relatorio.dto.RelatorioMovimentacaoItemResponse(
                    m.id,
                    m.dataHora,
                    m.tipoMovimentacao,
                    p.id,
                    p.codigo,
                    p.nome,
                    p.controleEspecial,
                    l.numeroLote,
                    m.quantidade,
                    m.saldoAnterior,
                    m.saldoPosterior,
                    m.motivo,
                    u.nome,
                    m.referenciaId,
                    COALESCE(m.unidadeMovimentada, p.unidadeMedida)
                )
                FROM MovimentacaoEstoque m
                JOIN m.produto p
                JOIN m.lote l
                JOIN m.usuario u
                WHERE p.id = COALESCE(:produtoId, p.id)
                  AND m.tipoMovimentacao = COALESCE(:tipo, m.tipoMovimentacao)
                  AND (CAST(:inicio AS timestamp) IS NULL OR m.dataHora >= :inicio)
                  AND (CAST(:fim AS timestamp) IS NULL OR m.dataHora <= :fim)
                ORDER BY m.dataHora DESC, m.id DESC
                """, RelatorioMovimentacaoItemResponse.class)
                .setParameter("produtoId", produtoId)
                .setParameter("tipo", tipoMovimentacao)
                .setParameter("inicio", inicio)
                .setParameter("fim", fim)
                .setMaxResults(500)
                .getResultList();
    }

    @Transactional(readOnly = true)
    public List<RelatorioDevolucaoItemResponse> gerarRelatorioDevolucoes(
            LocalDate dataInicio,
            LocalDate dataFim,
            DestinacaoItem destinacao,
            Long medicoId,
            String setor) {
        validarPeriodo(dataInicio, dataFim);
        LocalDateTime inicio = dataInicio != null ? dataInicio.atStartOfDay() : null;
        LocalDateTime fim = dataFim != null ? dataFim.atTime(23, 59, 59) : null;
        String setorNorm = (setor == null || setor.isBlank()) ? "" : setor.trim().toLowerCase(Locale.ROOT);

        return entityManager.createQuery("""
                SELECT new br.edu.ufape.hvu.sfar.relatorio.dto.RelatorioDevolucaoItemResponse(
                    c.id,
                    c.dataRegistro,
                    s.id,
                    s.numeroProtocolo,
                    m.nome,
                    s.setor,
                    p.codigo,
                    p.nome,
                    l.numeroLote,
                    c.destinacao,
                    c.quantidade,
                    c.numeroReceituario,
                    c.justificativa,
                    c.reintegradoAoEstoque,
                    c.regularizadoNoPrazo,
                    f.nome,
                    COALESCE(l.unidadeConteudo, p.unidadeMedida)
                )
                FROM ConferenciaDevolucaoItem c
                JOIN c.itemSolicitacao i
                JOIN i.solicitacao s
                JOIN s.medico m
                JOIN i.produto p
                JOIN c.lote l
                JOIN c.farmaceutico f
                WHERE m.id = COALESCE(:medicoId, m.id)
                  AND c.destinacao = COALESCE(:destinacao, c.destinacao)
                  AND (:setorNorm = '' OR LOWER(COALESCE(s.setor, '')) = :setorNorm)
                  AND (CAST(:inicio AS timestamp) IS NULL OR c.dataRegistro >= :inicio)
                  AND (CAST(:fim AS timestamp) IS NULL OR c.dataRegistro <= :fim)
                ORDER BY c.dataRegistro DESC, c.id DESC
                """, RelatorioDevolucaoItemResponse.class)
                .setParameter("medicoId", medicoId)
                .setParameter("destinacao", destinacao)
                .setParameter("setorNorm", setorNorm)
                .setParameter("inicio", inicio)
                .setParameter("fim", fim)
                .setMaxResults(500)
                .getResultList();
    }

    @Transactional(readOnly = true)
    public RelatorioControladosResponse gerarLivroControlados(
            LocalDate dataInicio,
            LocalDate dataFim,
            Long produtoId,
            Long medicoId) {
        validarPeriodo(dataInicio, dataFim);
        LocalDateTime inicio = dataInicio != null ? dataInicio.atStartOfDay() : null;
        LocalDateTime fim = dataFim != null ? dataFim.atTime(23, 59, 59) : null;

        List<RelatorioControladosResponse.ExtratoControladoItem> registros = new ArrayList<>();
        BigDecimal totalEntradas = BigDecimal.ZERO;
        BigDecimal totalDispensacoes = BigDecimal.ZERO;
        BigDecimal totalDevolucoes = BigDecimal.ZERO;
        BigDecimal totalDescartes = BigDecimal.ZERO;

        // 1. Entradas e ajustes/baixas especiais de controlados (apenas quando não filtrar por médico específico)
        if (medicoId == null) {
            List<MovimentacaoEstoque> movs = entityManager.createQuery("""
                    SELECT m
                    FROM MovimentacaoEstoque m
                    JOIN FETCH m.produto p
                    JOIN FETCH m.lote l
                    JOIN FETCH m.usuario u
                    WHERE p.controleEspecial = true
                      AND p.id = COALESCE(:produtoId, p.id)
                      AND (
                          m.tipoMovimentacao IN (
                              br.edu.ufape.hvu.sfar.estoque.domain.TipoMovimentacao.ENTRADA_NOTA,
                              br.edu.ufape.hvu.sfar.estoque.domain.TipoMovimentacao.ENTRADA_AVULSA,
                              br.edu.ufape.hvu.sfar.estoque.domain.TipoMovimentacao.SAIDA_DOACAO,
                              br.edu.ufape.hvu.sfar.estoque.domain.TipoMovimentacao.SAIDA_PERMUTA,
                              br.edu.ufape.hvu.sfar.estoque.domain.TipoMovimentacao.AJUSTE_INVENTARIO
                          )
                          OR (
                              m.tipoMovimentacao = br.edu.ufape.hvu.sfar.estoque.domain.TipoMovimentacao.SAIDA_DESCARTE
                              AND m.referenciaId IS NULL
                          )
                      )
                      AND (CAST(:inicio AS timestamp) IS NULL OR m.dataHora >= :inicio)
                      AND (CAST(:fim AS timestamp) IS NULL OR m.dataHora <= :fim)
                    """, MovimentacaoEstoque.class)
                    .setParameter("produtoId", produtoId)
                    .setParameter("inicio", inicio)
                    .setParameter("fim", fim)
                    .getResultList();

            for (MovimentacaoEstoque m : movs) {
                if (m.getTipoMovimentacao() == TipoMovimentacao.ENTRADA_NOTA
                        || m.getTipoMovimentacao() == TipoMovimentacao.ENTRADA_AVULSA) {
                    totalEntradas = totalEntradas.add(m.getQuantidade());
                } else if (m.getTipoMovimentacao() == TipoMovimentacao.SAIDA_DESCARTE) {
                    totalDescartes = totalDescartes.add(m.getQuantidade());
                }
                String unidade = m.getUnidadeMovimentada() != null
                        ? m.getUnidadeMovimentada()
                        : m.getLote().getUnidadeConsumo();
                registros.add(new RelatorioControladosResponse.ExtratoControladoItem(
                        m.getDataHora(),
                        m.getTipoMovimentacao().name(),
                        m.getProduto().getCodigo(),
                        m.getProduto().getNome(),
                        m.getLote().getNumeroLote(),
                        m.getLote().getDataValidade(),
                        m.getQuantidade(),
                        null,
                        null,
                        null,
                        null,
                        null,
                        null,
                        m.getUsuario().getNome(),
                        m.getMotivo(),
                        unidade
                ));
            }
        }

        // 2. Dispensações de controlados (com nº receituário, médico/CRMV e paciente)
        List<DispensacaoItem> dispensacoes = entityManager.createQuery("""
                SELECT d
                FROM DispensacaoItem d
                JOIN FETCH d.itemSolicitacao i
                JOIN FETCH i.produto p
                JOIN FETCH i.solicitacao s
                JOIN FETCH s.medico m
                LEFT JOIN FETCH s.animal a
                JOIN FETCH d.lote l
                JOIN FETCH d.farmaceutico f
                WHERE p.controleEspecial = true
                  AND d.estornada = false
                  AND p.id = COALESCE(:produtoId, p.id)
                  AND m.id = COALESCE(:medicoId, m.id)
                  AND (CAST(:inicio AS timestamp) IS NULL OR d.dataDispensacao >= :inicio)
                  AND (CAST(:fim AS timestamp) IS NULL OR d.dataDispensacao <= :fim)
                """, DispensacaoItem.class)
                .setParameter("produtoId", produtoId)
                .setParameter("medicoId", medicoId)
                .setParameter("inicio", inicio)
                .setParameter("fim", fim)
                .getResultList();

        for (DispensacaoItem d : dispensacoes) {
            totalDispensacoes = totalDispensacoes.add(d.getQuantidadeDispensada());
            var sol = d.getItemSolicitacao().getSolicitacao();
            registros.add(new RelatorioControladosResponse.ExtratoControladoItem(
                    d.getDataDispensacao(),
                    "DISPENSACAO",
                    d.getItemSolicitacao().getProduto().getCodigo(),
                    d.getItemSolicitacao().getProduto().getNome(),
                    d.getLote().getNumeroLote(),
                    d.getLote().getDataValidade(),
                    d.getQuantidadeDispensada(),
                    d.getNumeroReceituario(),
                    sol.getNumeroProtocolo(),
                    sol.getMedico().getNome(),
                    sol.getMedico().getCrmv(),
                    sol.obterIdentificacaoPaciente(),
                    sol.getAnimal() != null ? sol.getAnimal().getCodigoProntuario() : null,
                    d.getFarmaceutico().getNome(),
                    "Dispensação vinculada à solicitação " + sol.getNumeroProtocolo(),
                    d.getLote().getUnidadeConsumo()
            ));
        }

        // 3. Conferências de devolução e descarte de controlados
        List<ConferenciaDevolucaoItem> conferencias = entityManager.createQuery("""
                SELECT c
                FROM ConferenciaDevolucaoItem c
                JOIN FETCH c.itemSolicitacao i
                JOIN FETCH i.produto p
                JOIN FETCH i.solicitacao s
                JOIN FETCH s.medico m
                LEFT JOIN FETCH s.animal a
                JOIN FETCH c.lote l
                JOIN FETCH c.farmaceutico f
                WHERE p.controleEspecial = true
                  AND p.id = COALESCE(:produtoId, p.id)
                  AND m.id = COALESCE(:medicoId, m.id)
                  AND (CAST(:inicio AS timestamp) IS NULL OR c.dataRegistro >= :inicio)
                  AND (CAST(:fim AS timestamp) IS NULL OR c.dataRegistro <= :fim)
                """, ConferenciaDevolucaoItem.class)
                .setParameter("produtoId", produtoId)
                .setParameter("medicoId", medicoId)
                .setParameter("inicio", inicio)
                .setParameter("fim", fim)
                .getResultList();

        for (ConferenciaDevolucaoItem c : conferencias) {
            if (c.getDestinacao() == DestinacaoItem.RETORNO_ESTOQUE) {
                totalDevolucoes = totalDevolucoes.add(c.getQuantidade());
            } else if (c.getDestinacao().representaDescarteOuPerda()) {
                totalDescartes = totalDescartes.add(c.getQuantidade());
            }
            var sol = c.getItemSolicitacao().getSolicitacao();
            registros.add(new RelatorioControladosResponse.ExtratoControladoItem(
                    c.getDataRegistro(),
                    "CONFERENCIA_" + c.getDestinacao().name(),
                    c.getItemSolicitacao().getProduto().getCodigo(),
                    c.getItemSolicitacao().getProduto().getNome(),
                    c.getLote().getNumeroLote(),
                    c.getLote().getDataValidade(),
                    c.getQuantidade(),
                    c.getNumeroReceituario(),
                    sol.getNumeroProtocolo(),
                    sol.getMedico().getNome(),
                    sol.getMedico().getCrmv(),
                    sol.obterIdentificacaoPaciente(),
                    sol.getAnimal() != null ? sol.getAnimal().getCodigoProntuario() : null,
                    c.getFarmaceutico().getNome(),
                    c.getJustificativa() != null ? c.getJustificativa() : c.getObservacao(),
                    c.getLote().getUnidadeConsumo()
            ));
        }

        registros.sort(Comparator.comparing(
                RelatorioControladosResponse.ExtratoControladoItem::dataHora,
                Comparator.nullsLast(Comparator.reverseOrder())));

        return new RelatorioControladosResponse(
                registros.size(),
                totalEntradas,
                totalDispensacoes,
                totalDevolucoes,
                totalDescartes,
                registros
        );
    }

    private void validarPeriodo(LocalDate inicio, LocalDate fim) {
        if (inicio != null && fim != null && inicio.isAfter(fim)) {
            throw new SfarDomainException("A data inicial não pode ser posterior à data final.");
        }
    }

    private static BigDecimal toBigDecimal(Object value) {
        if (value == null) {
            return BigDecimal.ZERO;
        }
        if (value instanceof BigDecimal bd) {
            return bd;
        }
        return BigDecimal.valueOf(((Number) value).doubleValue());
    }
}
