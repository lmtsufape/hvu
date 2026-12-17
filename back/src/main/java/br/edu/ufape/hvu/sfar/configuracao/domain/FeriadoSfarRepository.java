package br.edu.ufape.hvu.sfar.configuracao.domain;

import java.time.LocalDate;
import java.util.List;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

@Repository
public interface FeriadoSfarRepository extends JpaRepository<FeriadoSfar, Long> {

    boolean existsByData(LocalDate data);

    boolean existsByDataAndDataFim(LocalDate data, LocalDate dataFim);

    boolean existsByDataAndDataFimAndIdNot(LocalDate data, LocalDate dataFim, long id);

    List<FeriadoSfar> findAllByOrderByDataAsc();
}
