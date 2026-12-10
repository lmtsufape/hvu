package br.edu.ufape.hvu.sfar.estoque.domain;

import java.time.LocalDateTime;
import java.util.List;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import br.edu.ufape.hvu.sfar.estoque.dto.AcessoFisicoResumoResponse;

public interface AcessoFisicoRepository extends JpaRepository<AcessoFisicoSfar, Long> {

    @Query("""
            SELECT new br.edu.ufape.hvu.sfar.estoque.dto.AcessoFisicoResumoResponse(
                a.id,
                a.nomeVisitante,
                a.cpf,
                a.dataHoraEntrada,
                a.dataHoraSaida,
                a.finalidade,
                a.acompanhante,
                f.nome,
                a.observacao
            )
            FROM AcessoFisicoSfar a
            JOIN a.farmaceutico f
            WHERE (CAST(:dataInicio AS timestamp) IS NULL OR a.dataHoraEntrada >= :dataInicio)
              AND (CAST(:dataFim AS timestamp) IS NULL OR a.dataHoraEntrada <= :dataFim)
              AND (:termoPattern = '' OR
                   LOWER(a.nomeVisitante) LIKE :termoPattern OR
                   LOWER(a.cpf) LIKE :termoPattern OR
                   LOWER(a.finalidade) LIKE :termoPattern OR
                   LOWER(a.acompanhante) LIKE :termoPattern)
            ORDER BY a.dataHoraEntrada DESC, a.id DESC
            """)
    List<AcessoFisicoResumoResponse> pesquisarResumo(
            @Param("termoPattern") String termoPattern,
            @Param("dataInicio") LocalDateTime dataInicio,
            @Param("dataFim") LocalDateTime dataFim);
}
