package br.edu.ufape.hvu.sfar.fornecedor.domain;

import java.util.List;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;
import br.edu.ufape.hvu.sfar.fornecedor.dto.FornecedorOptionResponse;

@Repository
public interface FornecedorRepository extends JpaRepository<Fornecedor, Long> {

    Optional<Fornecedor> findByCnpj(String cnpj);

    boolean existsByCnpj(String cnpj);

    boolean existsByCnpjAndIdNot(String cnpj, long id);

    List<Fornecedor> findAllByOrderByNomeAscIdAsc();

    @Query("""
            SELECT f FROM Fornecedor f
            WHERE (:filtrarAtivo = false OR f.ativo = :ativo)
              AND (:temTermo = false
                   OR LOWER(f.nome) LIKE :padrao
                   OR LOWER(COALESCE(f.nomeFantasia, '')) LIKE :padrao
                   OR LOWER(COALESCE(f.contato, '')) LIKE :padrao
                   OR LOWER(COALESCE(f.email, '')) LIKE :padrao
                   OR (:temDigitos = true AND f.cnpj LIKE :padraoDigitos))
            ORDER BY f.nome ASC, f.id ASC
            """)
    List<Fornecedor> pesquisar(
            @Param("temTermo") boolean temTermo,
            @Param("padrao") String padrao,
            @Param("temDigitos") boolean temDigitos,
            @Param("padraoDigitos") String padraoDigitos,
            @Param("filtrarAtivo") boolean filtrarAtivo,
            @Param("ativo") boolean ativo
    );

    @Query("""
            SELECT new br.edu.ufape.hvu.sfar.fornecedor.dto.FornecedorOptionResponse(
                f.id, f.nome, f.nomeFantasia, f.cnpj
            )
            FROM Fornecedor f
            WHERE f.ativo = true
            ORDER BY f.nome ASC, f.id ASC
            """)
    List<FornecedorOptionResponse> listarOpcoesAtivas();

    @Query(value = "SELECT EXISTS (SELECT 1 FROM sfar_nota_entrada WHERE fornecedor_id = :fornecedorId)", nativeQuery = true)
    boolean possuiVinculos(@Param("fornecedorId") long fornecedorId);
}
