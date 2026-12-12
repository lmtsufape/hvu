package br.edu.ufape.hvu.sfar.solicitacao.domain;

import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import jakarta.persistence.LockModeType;

public interface ProtocoloContadorRepository extends JpaRepository<ProtocoloContador, Integer> {

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("SELECT c FROM ProtocoloContador c WHERE c.ano = :ano")
    Optional<ProtocoloContador> findByAnoWithLock(@Param("ano") Integer ano);
}
