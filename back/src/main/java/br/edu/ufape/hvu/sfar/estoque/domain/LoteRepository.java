package br.edu.ufape.hvu.sfar.estoque.domain;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import br.edu.ufape.hvu.sfar.estoque.dto.LoteDisponivelOptionResponse;
import jakarta.persistence.LockModeType;

public interface LoteRepository extends JpaRepository<Lote, Long> {

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("SELECT l FROM Lote l WHERE l.id = :id")
    Optional<Lote> findByIdWithLock(@Param("id") Long id);

    @Query("""
            SELECT l
            FROM Lote l
            JOIN FETCH l.produto
            LEFT JOIN FETCH l.notaEntrada n
            LEFT JOIN FETCH n.fornecedor
            WHERE l.notaEntrada.id = :notaEntradaId
            ORDER BY l.id ASC
            """)
    List<Lote> findAllByNotaEntradaIdWithProduto(@Param("notaEntradaId") Long notaEntradaId);

    boolean existsByProdutoIdAndNumeroLoteIgnoreCase(Long produtoId, String numeroLote);

    @Query("""
            SELECT l
            FROM Lote l
            JOIN FETCH l.produto p
            LEFT JOIN FETCH l.notaEntrada n
            LEFT JOIN FETCH n.fornecedor f
            WHERE (:categoria = '' OR LOWER(p.categoria) = :categoria)
              AND l.situacao = COALESCE(:situacao, l.situacao)
              AND (:termoPattern = '' OR
                   LOWER(p.nome) LIKE :termoPattern OR
                   LOWER(p.codigo) LIKE :termoPattern OR
                   LOWER(l.numeroLote) LIKE :termoPattern OR
                   LOWER(l.fabricante) LIKE :termoPattern OR
                   LOWER(COALESCE(f.nome, '')) LIKE :termoPattern)
            ORDER BY l.dataValidade ASC, p.nome ASC, l.id ASC
            """)
    List<Lote> pesquisarComDetalhes(
            @Param("termoPattern") String termoPattern,
            @Param("categoria") String categoria,
            @Param("situacao") SituacaoLote situacao);

    @Query("""
            SELECT new br.edu.ufape.hvu.sfar.estoque.dto.LoteDisponivelOptionResponse(
                l.id,
                p.id,
                p.codigo,
                p.nome,
                l.numeroLote,
                l.dataValidade,
                l.quantidadeAtual,
                l.localizacaoArmazenamento,
                l.conteudoPorUnidade,
                l.unidadeConteudo,
                l.conteudoAbertoAtual,
                CASE
                    WHEN l.conteudoPorUnidade IS NOT NULL AND l.conteudoPorUnidade > 0
                    THEN (l.conteudoPorUnidade * l.quantidadeAtual) + l.conteudoAbertoAtual
                    ELSE CAST(l.quantidadeAtual AS bigdecimal)
                END
            )
            FROM Lote l
            JOIN l.produto p
            WHERE l.situacao = br.edu.ufape.hvu.sfar.estoque.domain.SituacaoLote.DISPONIVEL
              AND (l.quantidadeAtual > 0 OR l.conteudoAbertoAtual > 0)
              AND l.dataValidade >= :hoje
              AND p.id = COALESCE(:produtoId, p.id)
            ORDER BY
                CASE WHEN l.conteudoAbertoAtual > 0 THEN 0 ELSE 1 END ASC,
                l.dataValidade ASC,
                l.id ASC
            """)
    List<LoteDisponivelOptionResponse> listarDisponiveisFefo(
            @Param("produtoId") Long produtoId,
            @Param("hoje") LocalDate hoje);

    @Query("""
            SELECT l.produto.id,
                   COALESCE(SUM(
                       CASE
                           WHEN l.conteudoPorUnidade IS NOT NULL AND l.conteudoPorUnidade > 0
                           THEN (l.conteudoPorUnidade * l.quantidadeAtual) + l.conteudoAbertoAtual
                           ELSE CAST(l.quantidadeAtual AS bigdecimal)
                       END
                   ), 0),
                   COALESCE(SUM(
                       CASE
                           WHEN l.conteudoPorUnidade IS NOT NULL AND l.conteudoPorUnidade > 0
                           THEN ((l.conteudoPorUnidade * l.quantidadeAtual) + l.conteudoAbertoAtual) / l.conteudoPorUnidade
                           ELSE CAST(l.quantidadeAtual AS bigdecimal)
                       END
                   ), 0)
            FROM Lote l
            WHERE l.situacao = br.edu.ufape.hvu.sfar.estoque.domain.SituacaoLote.DISPONIVEL
              AND (l.quantidadeAtual > 0 OR l.conteudoAbertoAtual > 0)
              AND l.dataValidade >= :hoje
            GROUP BY l.produto.id
            """)
    List<Object[]> somarSaldoDisponivelPorProduto(@Param("hoje") LocalDate hoje);

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("""
            SELECT l
            FROM Lote l
            WHERE l.dataValidade < :hoje
              AND (l.quantidadeAtual > 0 OR l.conteudoAbertoAtual > 0)
              AND l.situacao <> br.edu.ufape.hvu.sfar.estoque.domain.SituacaoLote.VENCIDO
            ORDER BY l.id ASC
            """)
    List<Lote> findLotesExpiradosNaoMarcados(@Param("hoje") LocalDate hoje);

    @Query("""
            SELECT m.lote.id, MAX(m.dataHora)
            FROM MovimentacaoEstoque m
            GROUP BY m.lote.id
            """)
    List<Object[]> findUltimaMovimentacaoPorLote();

    @Query("""
            SELECT l
            FROM Lote l
            JOIN FETCH l.produto p
            LEFT JOIN FETCH l.notaEntrada n
            LEFT JOIN FETCH n.fornecedor f
            WHERE (l.quantidadeAtual > 0 OR l.conteudoAbertoAtual > 0)
              AND (
                  l.situacao IN (
                      br.edu.ufape.hvu.sfar.estoque.domain.SituacaoLote.VENCIDO,
                      br.edu.ufape.hvu.sfar.estoque.domain.SituacaoLote.QUARENTENA
                  )
                  OR NOT EXISTS (
                      SELECT 1
                      FROM MovimentacaoEstoque m
                      WHERE m.lote.id = l.id
                        AND m.dataHora >= :corteOciosidade
                  )
              )
            ORDER BY l.dataValidade ASC, l.id ASC
            """)
    List<Lote> findLotesOciososOuInserviveis(@Param("corteOciosidade") LocalDateTime corteOciosidade);
}
