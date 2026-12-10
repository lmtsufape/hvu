package br.edu.ufape.hvu.repository;

import java.util.List;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;
import br.edu.ufape.hvu.model.Produto;

@Repository
public interface ProdutoRepository extends JpaRepository<Produto, Long> {
    Optional<Produto> findByCodigo(String codigo);

    boolean existsByCodigo(String codigo);

    boolean existsByCodigoAndIdNot(String codigo, long id);

    List<Produto> findAllByOrderByNomeAscIdAsc();

    List<Produto> findByAtivoOrderByNomeAscIdAsc(boolean ativo);

    @Query("""
            SELECT p FROM Produto p
            WHERE LOWER(p.codigo) LIKE :padrao
               OR LOWER(p.nome) LIKE :padrao
               OR LOWER(p.categoria) LIKE :padrao
               OR LOWER(COALESCE(p.descricao, '')) LIKE :padrao
            ORDER BY p.nome ASC, p.id ASC
            """)
    List<Produto> pesquisarPorTermo(@Param("padrao") String padrao);

    @Query("""
            SELECT p FROM Produto p
            WHERE p.ativo = :ativo
              AND (LOWER(p.codigo) LIKE :padrao
                OR LOWER(p.nome) LIKE :padrao
                OR LOWER(p.categoria) LIKE :padrao
                OR LOWER(COALESCE(p.descricao, '')) LIKE :padrao)
            ORDER BY p.nome ASC, p.id ASC
            """)
    List<Produto> pesquisarPorTermoEAtivo(@Param("padrao") String padrao, @Param("ativo") boolean ativo);
}
