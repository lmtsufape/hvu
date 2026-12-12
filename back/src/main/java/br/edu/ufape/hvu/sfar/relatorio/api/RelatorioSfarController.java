package br.edu.ufape.hvu.sfar.relatorio.api;

import java.time.LocalDate;
import java.util.List;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import br.edu.ufape.hvu.sfar.estoque.domain.TipoMovimentacao;
import br.edu.ufape.hvu.sfar.relatorio.application.RelatorioSfarService;
import br.edu.ufape.hvu.sfar.relatorio.dto.RelatorioControladosResponse;
import br.edu.ufape.hvu.sfar.relatorio.dto.RelatorioDevolucaoItemResponse;
import br.edu.ufape.hvu.sfar.relatorio.dto.RelatorioMovimentacaoItemResponse;
import br.edu.ufape.hvu.sfar.relatorio.dto.RelatorioSolicitacoesResponse;
import br.edu.ufape.hvu.sfar.solicitacao.domain.CategoriaSolicitacao;
import br.edu.ufape.hvu.sfar.solicitacao.domain.DestinacaoItem;
import br.edu.ufape.hvu.sfar.solicitacao.domain.StatusSolicitacao;
import lombok.RequiredArgsConstructor;

@RestController
@RequestMapping("/api/v1/sfar/relatorios")
@PreAuthorize("hasRole('FARMACEUTICO')")
@RequiredArgsConstructor
public class RelatorioSfarController {

    private final RelatorioSfarService relatorioService;

    @GetMapping("/solicitacoes")
    public RelatorioSolicitacoesResponse relatorioSolicitacoes(
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate dataInicio,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate dataFim,
            @RequestParam(required = false) CategoriaSolicitacao categoria,
            @RequestParam(required = false) StatusSolicitacao status,
            @RequestParam(required = false) Long medicoId,
            @RequestParam(required = false) String setor,
            @RequestParam(required = false) Boolean somenteContingencia) {
        return relatorioService.gerarRelatorioSolicitacoes(
                dataInicio, dataFim, categoria, status, medicoId, setor, somenteContingencia);
    }

    @GetMapping("/movimentacoes")
    public List<RelatorioMovimentacaoItemResponse> relatorioMovimentacoes(
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate dataInicio,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate dataFim,
            @RequestParam(required = false) TipoMovimentacao tipoMovimentacao,
            @RequestParam(required = false) Long produtoId) {
        return relatorioService.gerarRelatorioMovimentacoes(dataInicio, dataFim, tipoMovimentacao, produtoId);
    }

    @GetMapping("/devolucoes")
    public List<RelatorioDevolucaoItemResponse> relatorioDevolucoes(
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate dataInicio,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate dataFim,
            @RequestParam(required = false) DestinacaoItem destinacao,
            @RequestParam(required = false) Long medicoId,
            @RequestParam(required = false) String setor) {
        return relatorioService.gerarRelatorioDevolucoes(dataInicio, dataFim, destinacao, medicoId, setor);
    }

    @GetMapping("/controlados")
    public RelatorioControladosResponse livroControlados(
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate dataInicio,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate dataFim,
            @RequestParam(required = false) Long produtoId,
            @RequestParam(required = false) Long medicoId) {
        return relatorioService.gerarLivroControlados(dataInicio, dataFim, produtoId, medicoId);
    }
}
