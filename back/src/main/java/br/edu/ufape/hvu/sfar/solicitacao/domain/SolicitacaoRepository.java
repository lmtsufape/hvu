package br.edu.ufape.hvu.sfar.solicitacao.domain;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import br.edu.ufape.hvu.sfar.solicitacao.dto.SolicitacaoResumoResponse;
import jakarta.persistence.LockModeType;

public interface SolicitacaoRepository extends JpaRepository<Solicitacao, Long> {

    boolean existsByNumeroProtocolo(String numeroProtocolo);

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("SELECT s FROM Solicitacao s WHERE s.id = :id")
    Optional<Solicitacao> findByIdWithLock(@Param("id") Long id);

    @Query("""
            SELECT s
            FROM Solicitacao s
            JOIN FETCH s.medico
            LEFT JOIN FETCH s.farmaceutico
            LEFT JOIN FETCH s.animal a
            LEFT JOIN FETCH a.raca r
            LEFT JOIN FETCH r.especie
            WHERE s.id = :id
            """)
    Optional<Solicitacao> findByIdWithDetalhes(@Param("id") Long id);

    @Query("""
            SELECT new br.edu.ufape.hvu.sfar.solicitacao.dto.SolicitacaoResumoResponse(
                s.id,
                s.numeroProtocolo,
                s.categoria,
                s.status,
                s.contingencia,
                s.foraExpediente,
                s.alertaReservaPessoal,
                s.dataCriacao,
                s.dataLimiteRetirada,
                s.entregueEm,
                m.id,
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
              AND (CAST(:dataInicio AS timestamp) IS NULL OR s.dataCriacao >= :dataInicio)
              AND (CAST(:dataFim AS timestamp) IS NULL OR s.dataCriacao <= :dataFim)
              AND (:somenteContingencia = false OR s.contingencia = true)
              AND (:somenteDevolucoes = false OR
                   s.status IN (
                       br.edu.ufape.hvu.sfar.solicitacao.domain.StatusSolicitacao.AGUARDANDO_DEVOLUCAO_KIT,
                       br.edu.ufape.hvu.sfar.solicitacao.domain.StatusSolicitacao.CONFERENCIA_KIT
                   ) OR s.dataDevolucaoMedico IS NOT NULL)
              AND (:termoPattern = '' OR
                   LOWER(s.numeroProtocolo) LIKE :termoPattern OR
                   LOWER(m.nome) LIKE :termoPattern OR
                   LOWER(COALESCE(m.crmv, '')) LIKE :termoPattern OR
                   LOWER(COALESCE(s.setor, '')) LIKE :termoPattern OR
                   LOWER(COALESCE(a.nome, '')) LIKE :termoPattern OR
                   LOWER(COALESCE(s.pacienteAvulso, '')) LIKE :termoPattern OR
                   LOWER(COALESCE(a.codigoProntuario, '')) LIKE :termoPattern)
            ORDER BY s.dataCriacao DESC, s.id DESC
            """)
    List<SolicitacaoResumoResponse> pesquisarResumo(
            @Param("termoPattern") String termoPattern,
            @Param("medicoId") Long medicoId,
            @Param("categoria") CategoriaSolicitacao categoria,
            @Param("status") StatusSolicitacao status,
            @Param("setorNorm") String setorNorm,
            @Param("dataInicio") LocalDateTime dataInicio,
            @Param("dataFim") LocalDateTime dataFim,
            @Param("somenteContingencia") boolean somenteContingencia,
            @Param("somenteDevolucoes") boolean somenteDevolucoes);

    @Query("""
            SELECT s
            FROM Solicitacao s
            WHERE s.medico.id = :medicoId
              AND s.contingencia = true
              AND s.contingenciaRegularizada = false
              AND s.status NOT IN (
                  br.edu.ufape.hvu.sfar.solicitacao.domain.StatusSolicitacao.CANCELADA,
                  br.edu.ufape.hvu.sfar.solicitacao.domain.StatusSolicitacao.VENCIDA_NAO_RETIRADA
              )
              AND s.prazoRegularizacaoContingencia IS NOT NULL
              AND s.prazoRegularizacaoContingencia < :agora
            ORDER BY s.prazoRegularizacaoContingencia ASC
            """)
    List<Solicitacao> findContingenciasVencidasPorMedico(
            @Param("medicoId") Long medicoId,
            @Param("agora") LocalDateTime agora);

    @Query("""
            SELECT s
            FROM Solicitacao s
            WHERE s.medico.id = :medicoId
              AND s.categoria = br.edu.ufape.hvu.sfar.solicitacao.domain.CategoriaSolicitacao.KIT_CIRURGICO
              AND s.status = br.edu.ufape.hvu.sfar.solicitacao.domain.StatusSolicitacao.AGUARDANDO_DEVOLUCAO_KIT
              AND s.dataLimiteDevolucaoKit IS NOT NULL
              AND s.dataLimiteDevolucaoKit < :agora
            ORDER BY s.dataLimiteDevolucaoKit ASC
            """)
    List<Solicitacao> findKitsAtrasadosPorMedico(
            @Param("medicoId") Long medicoId,
            @Param("agora") LocalDateTime agora);

    @Query("""
            SELECT s
            FROM Solicitacao s
            JOIN FETCH s.medico
            WHERE s.contingencia = true
              AND s.contingenciaRegularizada = false
              AND s.status NOT IN (
                  br.edu.ufape.hvu.sfar.solicitacao.domain.StatusSolicitacao.CANCELADA,
                  br.edu.ufape.hvu.sfar.solicitacao.domain.StatusSolicitacao.VENCIDA_NAO_RETIRADA
              )
              AND s.prazoRegularizacaoContingencia IS NOT NULL
              AND s.prazoRegularizacaoContingencia < :agora
            ORDER BY s.prazoRegularizacaoContingencia ASC
            """)
    List<Solicitacao> findContingenciasVencidasGlobal(@Param("agora") LocalDateTime agora);

    @Query("""
            SELECT s
            FROM Solicitacao s
            JOIN FETCH s.medico
            WHERE s.categoria = br.edu.ufape.hvu.sfar.solicitacao.domain.CategoriaSolicitacao.KIT_CIRURGICO
              AND s.status = br.edu.ufape.hvu.sfar.solicitacao.domain.StatusSolicitacao.AGUARDANDO_DEVOLUCAO_KIT
              AND s.dataLimiteDevolucaoKit IS NOT NULL
              AND s.dataLimiteDevolucaoKit < :agora
            ORDER BY s.dataLimiteDevolucaoKit ASC
            """)
    List<Solicitacao> findKitsAtrasadosGlobal(@Param("agora") LocalDateTime agora);

    @Query("""
            SELECT s
            FROM Solicitacao s
            LEFT JOIN FETCH s.animal
            WHERE s.medico.id = :medicoId
              AND s.entregueEm IS NOT NULL
              AND (
                  s.status = br.edu.ufape.hvu.sfar.solicitacao.domain.StatusSolicitacao.AGUARDANDO_DEVOLUCAO_KIT
                  OR (
                      s.status = br.edu.ufape.hvu.sfar.solicitacao.domain.StatusSolicitacao.CONCLUIDA
                      AND s.categoria <> br.edu.ufape.hvu.sfar.solicitacao.domain.CategoriaSolicitacao.KIT_CIRURGICO
                  )
              )
            ORDER BY s.dataCriacao DESC, s.id DESC
            """)
    List<Solicitacao> findDevolviveisPorMedico(@Param("medicoId") Long medicoId);

    @Query("""
            SELECT COUNT(s.id)
            FROM Solicitacao s
            WHERE s.contingencia = true
              AND s.contingenciaRegularizada = false
              AND s.status NOT IN (
                  br.edu.ufape.hvu.sfar.solicitacao.domain.StatusSolicitacao.CANCELADA,
                  br.edu.ufape.hvu.sfar.solicitacao.domain.StatusSolicitacao.VENCIDA_NAO_RETIRADA
              )
            """)
    long countContingenciasPendentes();

    long countByStatusIn(List<StatusSolicitacao> statuses);

    @Query("""
            SELECT s
            FROM Solicitacao s
            LEFT JOIN FETCH s.animal
            WHERE s.medico.id = :medicoId
              AND s.categoria = :categoria
            ORDER BY s.dataCriacao DESC, s.id DESC
            """)
    List<Solicitacao> findUltimasPorMedicoECategoria(
            @Param("medicoId") Long medicoId,
            @Param("categoria") CategoriaSolicitacao categoria,
            Pageable pageable);

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("""
            SELECT s
            FROM Solicitacao s
            WHERE s.status IN (
                br.edu.ufape.hvu.sfar.solicitacao.domain.StatusSolicitacao.DISPONIVEL_PARA_RETIRADA,
                br.edu.ufape.hvu.sfar.solicitacao.domain.StatusSolicitacao.ATENDIDA_PARCIALMENTE
            )
              AND s.entregueEm IS NULL
              AND s.dataLimiteRetirada IS NOT NULL
              AND s.dataLimiteRetirada < :agora
            ORDER BY s.id ASC
            """)
    List<Solicitacao> findSolicitacoesVencidasParaRetirada(@Param("agora") LocalDateTime agora);

    long countByStatus(StatusSolicitacao status);

    long countByAlertaReservaPessoalTrueAndStatusIn(List<StatusSolicitacao> statuses);

    @Query("""
            SELECT DISTINCT s.setor
            FROM Solicitacao s
            WHERE s.setor IS NOT NULL AND TRIM(s.setor) <> ''
            ORDER BY s.setor ASC
            """)
    List<String> findDistinctSetores();
}
