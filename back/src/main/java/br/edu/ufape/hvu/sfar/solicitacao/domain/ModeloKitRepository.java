package br.edu.ufape.hvu.sfar.solicitacao.domain;

import java.util.List;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface ModeloKitRepository extends JpaRepository<ModeloKit, Long> {

    boolean existsByNomeIgnoreCase(String nome);

    boolean existsByNomeIgnoreCaseAndIdNot(String nome, Long id);

    @Query("""
            SELECT DISTINCT m
            FROM ModeloKit m
            LEFT JOIN FETCH m.itens i
            LEFT JOIN FETCH i.produto
            WHERE (:apenasAtivos = false OR m.ativo = true)
            ORDER BY m.nome ASC
            """)
    List<ModeloKit> findAllWithItens(@Param("apenasAtivos") boolean apenasAtivos);

    @Query("""
            SELECT DISTINCT m
            FROM ModeloKit m
            LEFT JOIN FETCH m.itens i
            LEFT JOIN FETCH i.produto
            WHERE m.id = :id
            """)
    Optional<ModeloKit> findByIdWithItens(@Param("id") Long id);
}
