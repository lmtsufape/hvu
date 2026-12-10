package br.edu.ufape.hvu.repository;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;
import br.edu.ufape.hvu.model.Ficha;
import java.util.List;

@Repository
public interface FichaRepository extends JpaRepository<Ficha, Long> {
    @Query("SELECT f FROM Ficha f LEFT JOIN FETCH f.medico LEFT JOIN FETCH f.animal WHERE f.medico.id = :medicoId ORDER BY f.dataHora DESC, f.id DESC")
    List<Ficha> findByMedicoId(@Param("medicoId") Long medicoId);

    @Query("SELECT f FROM Ficha f LEFT JOIN FETCH f.medico LEFT JOIN FETCH f.animal WHERE f.animal.id = :animalId ORDER BY f.dataHora DESC, f.id DESC")
    List<Ficha> findByAnimalId(@Param("animalId") Long animalId);

    boolean existsByAnimalId(Long animalId);
}
