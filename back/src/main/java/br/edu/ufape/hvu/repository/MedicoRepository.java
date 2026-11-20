package br.edu.ufape.hvu.repository;

import java.util.List;
import br.edu.ufape.hvu.model.Especialidade;
import br.edu.ufape.hvu.model.Instituicao;
import jakarta.persistence.LockModeType;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;
import br.edu.ufape.hvu.model.Medico;

@Repository
public interface MedicoRepository extends JpaRepository<Medico, Long> {
	List<Medico> findByInstituicaoAndDeletedFalse (Instituicao instituicao);
	List<Medico> findByEspecialidadeAndDeletedFalse(Especialidade especialidade);
	List<Medico> findByDeletedFalse();
    Medico findByUserId(String userId);

	@Lock(LockModeType.PESSIMISTIC_WRITE)
	@Query("SELECT m FROM Medico m WHERE m.id = :id")
	Medico findByIdWithLock(@Param("id") Long id);
}