package br.edu.ufape.hvu.sfar.notificacao.domain;

import java.time.LocalDateTime;
import java.util.List;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import br.edu.ufape.hvu.sfar.notificacao.dto.NotificacaoResumoResponse;

public interface NotificacaoRepository extends JpaRepository<Notificacao, Long> {

    @Query("""
            SELECT new br.edu.ufape.hvu.sfar.notificacao.dto.NotificacaoResumoResponse(
                n.id,
                n.dataCriacao,
                n.titulo,
                n.mensagem,
                n.lida,
                n.lidaEm,
                n.tipoReferencia,
                n.referenciaId
            )
            FROM Notificacao n
            WHERE n.destinatario.id = :destinatarioId
              AND (:filtroLida = 'TODAS'
                   OR (:filtroLida = 'NAO_LIDAS' AND n.lida = false)
                   OR (:filtroLida = 'LIDAS' AND n.lida = true))
              AND (:termoPattern = ''
                   OR LOWER(n.titulo) LIKE :termoPattern
                   OR LOWER(n.mensagem) LIKE :termoPattern)
            ORDER BY n.lida ASC, n.dataCriacao DESC, n.id DESC
            """)
    List<NotificacaoResumoResponse> pesquisarPorDestinatario(
            @Param("destinatarioId") Long destinatarioId,
            @Param("filtroLida") String filtroLida,
            @Param("termoPattern") String termoPattern,
            Pageable pageable);

    long countByDestinatarioIdAndLidaFalse(Long destinatarioId);

    boolean existsByDestinatarioIdAndTipoReferenciaAndReferenciaIdAndLidaFalse(
            Long destinatarioId,
            TipoReferenciaNotificacao tipoReferencia,
            Long referenciaId);

    boolean existsByDestinatarioIdAndTituloIgnoreCase(Long destinatarioId, String titulo);

    @Modifying
    @Query("""
            UPDATE Notificacao n
            SET n.lida = true, n.lidaEm = :agora
            WHERE n.destinatario.id = :destinatarioId
              AND n.lida = false
            """)
    int marcarTodasComoLidas(@Param("destinatarioId") Long destinatarioId, @Param("agora") LocalDateTime agora);
}
