package br.edu.ufape.hvu.sfar.solicitacao.domain;

import java.util.List;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface ReservaKitItemRepository extends JpaRepository<ReservaKitItem, Long> {

    @Query("""
            SELECT r
            FROM ReservaKitItem r
            JOIN FETCH r.itemSolicitacao i
            JOIN FETCH r.lote l
            JOIN FETCH r.farmaceutico f
            WHERE i.solicitacao.id = :solicitacaoId
            ORDER BY r.dataReserva ASC, r.id ASC
            """)
    List<ReservaKitItem> findAllBySolicitacaoIdWithDetalhes(@Param("solicitacaoId") Long solicitacaoId);

    @Query("""
            SELECT r
            FROM ReservaKitItem r
            JOIN FETCH r.itemSolicitacao i
            JOIN FETCH r.lote l
            WHERE i.solicitacao.id = :solicitacaoId
              AND r.ativa = true
            ORDER BY r.id ASC
            """)
    List<ReservaKitItem> findAtivasBySolicitacaoId(@Param("solicitacaoId") Long solicitacaoId);
}
