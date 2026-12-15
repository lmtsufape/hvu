package br.edu.ufape.hvu.sfar.farmaceutico.domain;

import java.util.List;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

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

    long countByDeletedFalseAndAtivoTrue();
}
