package br.edu.ufape.hvu.sfar.estoque.application;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Map;
import org.springframework.stereotype.Component;
import br.edu.ufape.hvu.sfar.estoque.domain.AcessoFisicoSfar;
import br.edu.ufape.hvu.sfar.estoque.domain.Lote;
import br.edu.ufape.hvu.sfar.estoque.domain.NotaEntrada;
import br.edu.ufape.hvu.sfar.estoque.dto.AcessoFisicoResumoResponse;
import br.edu.ufape.hvu.sfar.estoque.dto.LoteEstoqueResumoResponse;
import br.edu.ufape.hvu.sfar.estoque.dto.LoteNotaResumoResponse;
import br.edu.ufape.hvu.sfar.estoque.dto.NotaEntradaDetalheResponse;
import br.edu.ufape.hvu.sfar.produto.domain.Produto;

@Component
public class EstoqueMapper {

    public NotaEntradaDetalheResponse toNotaDetalheResponse(NotaEntrada nota, List<Lote> lotes) {
        List<LoteNotaResumoResponse> itens = lotes.stream()
                .map(this::toLoteNotaResumo)
                .toList();

        return new NotaEntradaDetalheResponse(
                nota.getId(),
                nota.getNumeroNotaFiscal(),
                nota.getSerie(),
                nota.getDataEmissao(),
                nota.getDataRecebimento(),
                nota.getFornecedor().getId(),
                nota.getFornecedor().getNome(),
                nota.getFornecedor().getCnpj(),
                nota.getFarmaceutico().getNome(),
                nota.getFarmaceutico().getCrf(),
                nota.getValorTotal(),
                nota.getProcessoVinculado(),
                nota.getAtesteTecnico(),
                nota.getObservacao(),
                nota.possuiPdf(),
                nota.getArquivoPdfNome(),
                nota.getCriadoEm(),
                itens
        );
    }

    public LoteNotaResumoResponse toLoteNotaResumo(Lote lote) {
        Produto p = lote.getProduto();
        BigDecimal totalInicial = lote.getValorUnitarioCompra()
                .multiply(BigDecimal.valueOf(lote.getQuantidadeInicial()));
        return new LoteNotaResumoResponse(
                lote.getId(),
                p.getId(),
                p.getCodigo(),
                p.getNome(),
                p.getUnidadeMedida(),
                lote.getNumeroLote(),
                lote.getFabricante(),
                lote.getDataFabricacao(),
                lote.getDataValidade(),
                lote.getQuantidadeInicial(),
                lote.getQuantidadeAtual(),
                lote.getValorUnitarioCompra(),
                totalInicial,
                lote.getLocalizacaoArmazenamento(),
                lote.getSituacao(),
                lote.isFracionavel(),
                lote.getConteudoPorUnidade(),
                lote.getUnidadeConteudo(),
                lote.getConteudoAbertoAtual(),
                lote.getSaldoTotalConteudo()
        );
    }

    public LoteEstoqueResumoResponse toLoteEstoqueResumo(
            Lote lote,
            Map<Long, BigDecimal> saldoDisponivelPorProduto,
            Map<Long, BigDecimal> unidadesEquivalentesPorProduto,
            Map<Long, LocalDateTime> ultimaMovPorLote) {
        Produto p = lote.getProduto();
        BigDecimal saldoProduto = saldoDisponivelPorProduto.getOrDefault(p.getId(), BigDecimal.ZERO);
        BigDecimal unidadesEq = unidadesEquivalentesPorProduto.getOrDefault(p.getId(), BigDecimal.ZERO);
        boolean abaixoMinimo = p.isAtivo()
                && p.getEstoqueMinimo() > 0
                && unidadesEq.compareTo(BigDecimal.valueOf(p.getEstoqueMinimo())) < 0;
        NotaEntrada nota = lote.getNotaEntrada();

        return new LoteEstoqueResumoResponse(
                lote.getId(),
                p.getId(),
                p.getCodigo(),
                p.getNome(),
                p.getDescricao(),
                p.getCategoria(),
                p.getUnidadeMedida(),
                p.isControleEspecial(),
                p.getDocumentoRegistro(),
                p.getEstoqueMinimo(),
                p.getEstoqueMaximo(),
                saldoProduto,
                abaixoMinimo,
                lote.getNumeroLote(),
                lote.getFabricante(),
                lote.getDataFabricacao(),
                lote.getDataValidade(),
                lote.getQuantidadeInicial(),
                lote.getQuantidadeAtual(),
                lote.getValorUnitarioCompra(),
                lote.calcularValorTotalAtual(),
                lote.getLocalizacaoArmazenamento(),
                lote.getSituacao(),
                nota != null ? nota.getId() : null,
                nota != null ? nota.getNumeroNotaFiscal() : null,
                nota != null && nota.getFornecedor() != null ? nota.getFornecedor().getNome() : null,
                ultimaMovPorLote.get(lote.getId()),
                lote.isFracionavel(),
                lote.getConteudoPorUnidade(),
                lote.getUnidadeConteudo(),
                lote.getConteudoAbertoAtual(),
                lote.getSaldoTotalConteudo()
        );
    }

    public AcessoFisicoResumoResponse toAcessoResumo(AcessoFisicoSfar acesso) {
        return new AcessoFisicoResumoResponse(
                acesso.getId(),
                acesso.getNomeVisitante(),
                acesso.getCpf(),
                acesso.getDataHoraEntrada(),
                acesso.getDataHoraSaida(),
                acesso.getFinalidade(),
                acesso.getAcompanhante(),
                acesso.getFarmaceutico().getNome(),
                acesso.getObservacao()
        );
    }
}
