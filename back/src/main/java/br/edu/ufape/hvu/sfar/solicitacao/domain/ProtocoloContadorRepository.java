package br.edu.ufape.hvu.sfar.solicitacao.domain;

import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import jakarta.persistence.LockModeType;

public interface ProtocoloContadorRepository extends JpaRepository<ProtocoloContador, Integer> {

    @Modifying
    @Query(value = "INSERT INTO sfar_protocolo_contador (ano, ultimo_numero) VALUES (:ano, 0) ON CONFLICT (ano) DO NOTHING", nativeQuery = true)
    void garantirExistenciaAno(@Param("ano") Integer ano);

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("SELECT c FROM ProtocoloContador c WHERE c.ano = :ano")
    Optional<ProtocoloContador> findByAnoWithLock(@Param("ano") Integer ano);
}
