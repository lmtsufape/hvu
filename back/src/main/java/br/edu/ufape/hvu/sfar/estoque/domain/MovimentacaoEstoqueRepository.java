package br.edu.ufape.hvu.sfar.estoque.domain;

import java.time.LocalDateTime;
import java.util.List;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import br.edu.ufape.hvu.sfar.estoque.dto.MovimentacaoResumoResponse;

public interface MovimentacaoEstoqueRepository extends JpaRepository<MovimentacaoEstoque, Long> {

    @Query("""
            SELECT new br.edu.ufape.hvu.sfar.estoque.dto.MovimentacaoResumoResponse(
                m.id,
                m.dataHora,
                m.tipoMovimentacao,
                l.id,
                l.numeroLote,
                p.id,
                p.codigo,
                p.nome,
                COALESCE(m.unidadeMovimentada, p.unidadeMedida),
                m.quantidade,
                m.saldoAnterior,
                m.saldoPosterior,
                u.nome,
                m.motivo,
                m.observacao,
                m.referenciaId
            )
            FROM MovimentacaoEstoque m
            JOIN m.lote l
            JOIN m.produto p
            JOIN m.usuario u
            WHERE l.id = COALESCE(:loteId, l.id)
              AND p.id = COALESCE(:produtoId, p.id)
              AND m.tipoMovimentacao = COALESCE(:tipo, m.tipoMovimentacao)
              AND (CAST(:dataInicio AS timestamp) IS NULL OR m.dataHora >= :dataInicio)
              AND (CAST(:dataFim AS timestamp) IS NULL OR m.dataHora <= :dataFim)
            ORDER BY m.dataHora DESC, m.id DESC
            """)
    List<MovimentacaoResumoResponse> pesquisarResumo(
            @Param("loteId") Long loteId,
            @Param("produtoId") Long produtoId,
            @Param("tipo") TipoMovimentacao tipo,
            @Param("dataInicio") LocalDateTime dataInicio,
            @Param("dataFim") LocalDateTime dataFim);
}
