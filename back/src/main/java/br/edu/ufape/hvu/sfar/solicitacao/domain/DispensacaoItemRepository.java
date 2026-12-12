package br.edu.ufape.hvu.sfar.solicitacao.domain;

import java.util.List;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface DispensacaoItemRepository extends JpaRepository<DispensacaoItem, Long> {

    @Query("""
            SELECT d
            FROM DispensacaoItem d
            JOIN FETCH d.itemSolicitacao i
            JOIN FETCH d.lote l
            JOIN FETCH d.farmaceutico f
            WHERE i.solicitacao.id = :solicitacaoId
            ORDER BY d.dataDispensacao ASC, d.id ASC
            """)
    List<DispensacaoItem> findAllBySolicitacaoIdWithDetalhes(@Param("solicitacaoId") Long solicitacaoId);
}
