package br.edu.ufape.hvu.repository;

import java.util.List;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;
import br.edu.ufape.hvu.model.Fornecedor;

@Repository
public interface FornecedorRepository extends JpaRepository<Fornecedor, Long> {
    Optional<Fornecedor> findByCnpj(String cnpj);

    boolean existsByCnpj(String cnpj);

    boolean existsByCnpjAndIdNot(String cnpj, long id);

    List<Fornecedor> findAllByOrderByNomeAscIdAsc();

    List<Fornecedor> findByAtivoOrderByNomeAscIdAsc(boolean ativo);

    @Query("""
            SELECT f FROM Fornecedor f
            WHERE LOWER(f.nome) LIKE :padrao
               OR LOWER(COALESCE(f.contato, '')) LIKE :padrao
               OR LOWER(COALESCE(f.email, '')) LIKE :padrao
               OR (:temDigitos = true AND f.cnpj LIKE :padraoDigitos)
            ORDER BY f.nome ASC, f.id ASC
            """)
    List<Fornecedor> pesquisarPorTermo(
            @Param("padrao") String padrao,
            @Param("temDigitos") boolean temDigitos,
            @Param("padraoDigitos") String padraoDigitos);

    @Query("""
            SELECT f FROM Fornecedor f
            WHERE f.ativo = :ativo
              AND (LOWER(f.nome) LIKE :padrao
                OR LOWER(COALESCE(f.contato, '')) LIKE :padrao
                OR LOWER(COALESCE(f.email, '')) LIKE :padrao
                OR (:temDigitos = true AND f.cnpj LIKE :padraoDigitos))
            ORDER BY f.nome ASC, f.id ASC
            """)
    List<Fornecedor> pesquisarPorTermoEAtivo(
            @Param("padrao") String padrao,
            @Param("temDigitos") boolean temDigitos,
            @Param("padraoDigitos") String padraoDigitos,
            @Param("ativo") boolean ativo);
}
