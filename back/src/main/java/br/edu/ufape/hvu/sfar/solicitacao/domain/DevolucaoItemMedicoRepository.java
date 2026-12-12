package br.edu.ufape.hvu.sfar.solicitacao.domain;

import java.util.List;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface DevolucaoItemMedicoRepository extends JpaRepository<DevolucaoItemMedico, Long> {

    @Query("""
            SELECT d
            FROM DevolucaoItemMedico d
            JOIN FETCH d.itemSolicitacao i
            JOIN FETCH i.produto
            JOIN FETCH d.lote
            WHERE d.solicitacao.id = :solicitacaoId
            ORDER BY d.id ASC
            """)
    List<DevolucaoItemMedico> findAllBySolicitacaoIdWithDetalhes(@Param("solicitacaoId") Long solicitacaoId);
}
