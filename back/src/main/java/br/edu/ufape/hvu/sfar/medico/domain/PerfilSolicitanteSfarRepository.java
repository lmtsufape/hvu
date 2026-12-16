package br.edu.ufape.hvu.sfar.medico.domain;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

@Repository
public interface PerfilSolicitanteSfarRepository extends JpaRepository<PerfilSolicitanteSfar, Long> {
}
