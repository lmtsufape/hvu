package br.edu.ufape.hvu.sfar.configuracao.domain;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

@Repository
public interface ConfiguracaoSfarRepository extends JpaRepository<ConfiguracaoSfar, Short> {
}
