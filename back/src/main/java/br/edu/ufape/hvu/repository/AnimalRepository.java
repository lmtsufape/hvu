package br.edu.ufape.hvu.repository;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;
import br.edu.ufape.hvu.model.Animal;
import java.util.List;
import br.edu.ufape.hvu.controller.dto.response.AnimalERacaPorOrigemResponse;
import br.edu.ufape.hvu.controller.dto.response.PacienteFlatResponse;
import br.edu.ufape.hvu.model.enums.OrigemAnimal;

@Repository
public interface AnimalRepository extends JpaRepository<Animal, Long> {

    @Query("SELECT a FROM Animal a WHERE a.origemAnimal = :origem")
    List<Animal> findByOrigemAnimal(@Param("origem") br.edu.ufape.hvu.model.enums.OrigemAnimal origem);

    @Query("""
            SELECT new br.edu.ufape.hvu.controller.dto.response.AnimalERacaPorOrigemResponse(
                a.id,
                a.nome,
                a.raca.nome
            )
            FROM Animal a
            WHERE a.origemAnimal = :origem
            """)
    List<AnimalERacaPorOrigemResponse> findAnimaisERacasPorOrigem(
            @Param("origem") OrigemAnimal origem);

    @Query("""
            SELECT new br.edu.ufape.hvu.controller.dto.response.PacienteFlatResponse(
                a.id,
                a.nome,
                e.nome,
                r.nome,
                a.codigoProntuario,
                t.nome
            )
            FROM Animal a
            LEFT JOIN a.raca r
            LEFT JOIN r.especie e
            LEFT JOIN a.tutor t
            WHERE (CAST(:nome AS string) IS NULL OR CAST(:nome AS string) = '' OR LOWER(a.nome) LIKE LOWER(CONCAT('%', CAST(:nome AS string), '%')))
              AND (CAST(:raca AS string) IS NULL OR CAST(:raca AS string) = '' OR LOWER(r.nome) LIKE LOWER(CONCAT('%', CAST(:raca AS string), '%')))
            ORDER BY a.nome ASC
            """)
    List<PacienteFlatResponse> findPacientesFlat(
            @Param("nome") String nome,
            @Param("raca") String raca);

    @Query("""
            SELECT new br.edu.ufape.hvu.controller.dto.response.PacienteFlatResponse(
                a.id,
                a.nome,
                e.nome,
                r.nome,
                a.codigoProntuario,
                t.nome
            )
            FROM Animal a
            LEFT JOIN a.raca r
            LEFT JOIN r.especie e
            LEFT JOIN a.tutor t
            WHERE a.origemAnimal = :origem
              AND (CAST(:nome AS string) IS NULL OR CAST(:nome AS string) = '' OR LOWER(a.nome) LIKE LOWER(CONCAT('%', CAST(:nome AS string), '%')))
              AND (CAST(:raca AS string) IS NULL OR CAST(:raca AS string) = '' OR LOWER(r.nome) LIKE LOWER(CONCAT('%', CAST(:raca AS string), '%')))
            ORDER BY a.nome ASC
            """)
    List<PacienteFlatResponse> findPacientesFlatByOrigem(
            @Param("origem") OrigemAnimal origem,
            @Param("nome") String nome,
            @Param("raca") String raca);
}
