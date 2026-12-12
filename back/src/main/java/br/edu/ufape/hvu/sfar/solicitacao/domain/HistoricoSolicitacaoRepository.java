package br.edu.ufape.hvu.sfar.solicitacao.domain;

import java.util.List;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface HistoricoSolicitacaoRepository extends JpaRepository<HistoricoSolicitacao, Long> {

    @Query("""
            SELECT h
            FROM HistoricoSolicitacao h
            JOIN FETCH h.usuario
            WHERE h.solicitacao.id = :solicitacaoId
            ORDER BY h.dataHora ASC, h.id ASC
            """)
    List<HistoricoSolicitacao> findAllBySolicitacaoIdWithUsuario(@Param("solicitacaoId") Long solicitacaoId);
}
