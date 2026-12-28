package br.edu.ufape.hvu.sfar.produto.domain;

import java.util.List;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;
import br.edu.ufape.hvu.sfar.produto.dto.ProdutoOptionResponse;

@Repository
public interface ProdutoRepository extends JpaRepository<Produto, Long> {

    Optional<Produto> findByCodigo(String codigo);

    boolean existsByCodigo(String codigo);

    boolean existsByCodigoAndIdNot(String codigo, long id);

    List<Produto> findAllByOrderByNomeAscIdAsc();

    @Query("""
            SELECT p FROM Produto p
            WHERE (:filtrarAtivo = false OR p.ativo = :ativo)
              AND (:filtrarControleEspecial = false OR p.controleEspecial = :controleEspecial)
              AND (:filtrarCategoria = false OR LOWER(p.categoria) = :categoria)
              AND (:temTermo = false
                   OR LOWER(p.codigo) LIKE :padrao
                   OR LOWER(p.nome) LIKE :padrao
                   OR LOWER(p.categoria) LIKE :padrao
                   OR LOWER(COALESCE(p.descricao, '')) LIKE :padrao)
            ORDER BY p.nome ASC, p.id ASC
            """)
    List<Produto> pesquisar(
            @Param("temTermo") boolean temTermo,
            @Param("padrao") String padrao,
            @Param("filtrarAtivo") boolean filtrarAtivo,
            @Param("ativo") boolean ativo,
            @Param("filtrarCategoria") boolean filtrarCategoria,
            @Param("categoria") String categoria,
            @Param("filtrarControleEspecial") boolean filtrarControleEspecial,
            @Param("controleEspecial") boolean controleEspecial
    );

    @Query("""
            SELECT new br.edu.ufape.hvu.sfar.produto.dto.ProdutoOptionResponse(
                p.id, p.codigo, p.nome, p.unidadeMedida, p.controleEspecial, p.exigeReceituario,
                p.fracionavel, p.conteudoPorUnidade, p.unidadeConteudo
            )
            FROM Produto p
            WHERE p.ativo = true
              AND (:filtrarControleEspecial = false OR p.controleEspecial = :controleEspecial)
            ORDER BY p.nome ASC, p.id ASC
            """)
    List<ProdutoOptionResponse> listarOpcoesAtivas(
            @Param("filtrarControleEspecial") boolean filtrarControleEspecial,
            @Param("controleEspecial") boolean controleEspecial
    );

    @Query(value = """
            SELECT (
                EXISTS (SELECT 1 FROM sfar_lote WHERE produto_id = :produtoId)
                OR EXISTS (SELECT 1 FROM sfar_movimentacao_estoque WHERE produto_id = :produtoId)
                OR EXISTS (SELECT 1 FROM sfar_item_solicitacao WHERE produto_id = :produtoId)
                OR EXISTS (SELECT 1 FROM sfar_modelo_kit_item WHERE produto_id = :produtoId)
            )
            """, nativeQuery = true)
    boolean possuiVinculos(@Param("produtoId") long produtoId);
}
