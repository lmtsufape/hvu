package br.edu.ufape.hvu.sfar.estoque.domain;

import java.time.LocalDate;
import java.util.List;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import br.edu.ufape.hvu.sfar.estoque.dto.NotaEntradaResumoResponse;

public interface NotaEntradaRepository extends JpaRepository<NotaEntrada, Long> {

    boolean existsByFornecedorIdAndNumeroNotaFiscalIgnoreCaseAndSerieIgnoreCase(
            Long fornecedorId,
            String numeroNotaFiscal,
            String serie);

    boolean existsByFornecedorIdAndNumeroNotaFiscalIgnoreCaseAndSerieIgnoreCaseAndIdNot(
            Long fornecedorId,
            String numeroNotaFiscal,
            String serie,
            Long id);

    Optional<NotaEntrada> findByFornecedorIdAndNumeroNotaFiscalIgnoreCaseAndSerieIgnoreCase(
            Long fornecedorId,
            String numeroNotaFiscal,
            String serie);

    @Query("""
            SELECT n
            FROM NotaEntrada n
            JOIN FETCH n.fornecedor
            JOIN FETCH n.farmaceutico
            WHERE n.id = :id
            """)
    Optional<NotaEntrada> findByIdWithDetalhes(@Param("id") Long id);

    @Query("""
            SELECT new br.edu.ufape.hvu.sfar.estoque.dto.NotaEntradaResumoResponse(
                n.id,
                n.numeroNotaFiscal,
                n.serie,
                n.dataEmissao,
                n.dataRecebimento,
                f.id,
                f.nome,
                n.atesteTecnico,
                n.processoVinculado,
                n.valorTotal,
                CASE WHEN n.arquivoPdfPath IS NOT NULL AND n.arquivoPdfPath <> '' THEN true ELSE false END,
                n.arquivoPdfNome,
                (SELECT COUNT(l.id) FROM Lote l WHERE l.notaEntrada.id = n.id)
            )
            FROM NotaEntrada n
            JOIN n.fornecedor f
            WHERE f.id = COALESCE(:fornecedorId, f.id)
              AND (CAST(:dataInicio AS date) IS NULL OR n.dataRecebimento >= :dataInicio)
              AND (CAST(:dataFim AS date) IS NULL OR n.dataRecebimento <= :dataFim)
              AND (:termoPattern = '' OR
                   LOWER(n.numeroNotaFiscal) LIKE :termoPattern OR
                   LOWER(COALESCE(n.processoVinculado, '')) LIKE :termoPattern OR
                   LOWER(n.atesteTecnico) LIKE :termoPattern OR
                   LOWER(f.nome) LIKE :termoPattern)
            ORDER BY n.dataRecebimento DESC, n.id DESC
            """)
    List<NotaEntradaResumoResponse> pesquisarResumo(
            @Param("termoPattern") String termoPattern,
            @Param("fornecedorId") Long fornecedorId,
            @Param("dataInicio") LocalDate dataInicio,
            @Param("dataFim") LocalDate dataFim);
}
