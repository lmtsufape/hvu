package br.edu.ufape.hvu.sfar.farmaceutico.domain;

import java.util.List;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.stereotype.Repository;
import jakarta.persistence.LockModeType;

@Repository
public interface FarmaceuticoRepository extends JpaRepository<Farmaceutico, Long> {

    Optional<Farmaceutico> findByUserId(String userId);

    Optional<Farmaceutico> findByCrf(String crf);

    boolean existsByCrf(String crf);

    boolean existsByCrfAndIdNot(String crf, long id);

    boolean existsByEmailIgnoreCase(String email);

    boolean existsByEmailIgnoreCaseAndIdNot(String email, long id);

    boolean existsByCpf(String cpf);

    List<Farmaceutico> findByDeletedFalseOrderByNomeAscIdAsc();

    List<Farmaceutico> findByDeletedFalseAndAtivoTrueOrderByNomeAscIdAsc();

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("SELECT f FROM Farmaceutico f WHERE f.deleted = false AND f.ativo = true ORDER BY f.id ASC")
    List<Farmaceutico> findAtivosWithLock();

    long countByDeletedFalseAndAtivoTrue();
}
