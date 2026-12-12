package br.edu.ufape.hvu.sfar.solicitacao.domain;

import java.util.List;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface ConferenciaDevolucaoItemRepository extends JpaRepository<ConferenciaDevolucaoItem, Long> {

    @Query("""
            SELECT c
            FROM ConferenciaDevolucaoItem c
            JOIN FETCH c.itemSolicitacao i
            JOIN FETCH i.produto
            JOIN FETCH c.lote l
            JOIN FETCH c.farmaceutico f
            WHERE i.solicitacao.id = :solicitacaoId
            ORDER BY c.dataRegistro ASC, c.id ASC
            """)
    List<ConferenciaDevolucaoItem> findAllBySolicitacaoIdWithDetalhes(@Param("solicitacaoId") Long solicitacaoId);
}
