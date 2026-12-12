package br.edu.ufape.hvu.sfar.solicitacao.domain;

import java.time.LocalDateTime;
import java.util.Collection;
import java.util.List;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface ItemSolicitacaoRepository extends JpaRepository<ItemSolicitacao, Long> {

    @Query("""
            SELECT i
            FROM ItemSolicitacao i
            JOIN FETCH i.produto
            WHERE i.solicitacao.id = :solicitacaoId
            ORDER BY i.id ASC
            """)
    List<ItemSolicitacao> findAllBySolicitacaoIdWithProduto(@Param("solicitacaoId") Long solicitacaoId);

    @Query("""
            SELECT i.produto.id, AVG(i.quantidadeSolicitada), COUNT(i.id)
            FROM ItemSolicitacao i
            JOIN i.solicitacao s
            WHERE s.medico.id = :medicoId
              AND i.produto.id IN :produtoIds
              AND s.dataCriacao >= :desde
              AND s.status NOT IN (
                  br.edu.ufape.hvu.sfar.solicitacao.domain.StatusSolicitacao.CANCELADA,
                  br.edu.ufape.hvu.sfar.solicitacao.domain.StatusSolicitacao.VENCIDA_NAO_RETIRADA
              )
              AND s.id <> COALESCE(:excluirSolicitacaoId, -1L)
            GROUP BY i.produto.id
            """)
    List<Object[]> calcularMediaHistoricaPorMedicoEProdutos(
            @Param("medicoId") Long medicoId,
            @Param("produtoIds") Collection<Long> produtoIds,
            @Param("desde") LocalDateTime desde,
            @Param("excluirSolicitacaoId") Long excluirSolicitacaoId);
}
