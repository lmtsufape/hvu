package br.edu.ufape.hvu.sfar.estoque.api;

import java.time.LocalDate;
import java.util.List;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import br.edu.ufape.hvu.sfar.estoque.application.EstoqueService;
import br.edu.ufape.hvu.sfar.estoque.domain.SituacaoLote;
import br.edu.ufape.hvu.sfar.estoque.domain.TipoMovimentacao;
import br.edu.ufape.hvu.sfar.estoque.dto.AjusteInventarioRequest;
import br.edu.ufape.hvu.sfar.estoque.dto.AlterarSituacaoLoteRequest;
import br.edu.ufape.hvu.sfar.estoque.dto.AlterarValidadeLoteRequest;
import br.edu.ufape.hvu.sfar.estoque.dto.BaixaEspecialLoteRequest;
import br.edu.ufape.hvu.sfar.estoque.dto.IndicadoresEstoqueResponse;
import br.edu.ufape.hvu.sfar.estoque.dto.LoteDisponivelOptionResponse;
import br.edu.ufape.hvu.sfar.estoque.dto.LoteEstoqueResumoResponse;
import br.edu.ufape.hvu.sfar.estoque.dto.MovimentacaoResumoResponse;
import br.edu.ufape.hvu.sfar.estoque.dto.RegistrarEntradaAvulsaRequest;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;

@RestController
@RequestMapping("/api/v1/sfar/estoque")
@PreAuthorize("hasRole('FARMACEUTICO')")
@RequiredArgsConstructor
public class EstoqueController {

    private final EstoqueService estoqueService;

    @GetMapping("/lotes")
    public List<LoteEstoqueResumoResponse> listarLotes(
            @RequestParam(required = false) String termo,
            @RequestParam(required = false) String categoria,
            @RequestParam(required = false) SituacaoLote situacao,
            @RequestParam(required = false) Boolean estoqueBaixo) {
        return estoqueService.listarLotes(termo, categoria, situacao, estoqueBaixo);
    }

    @GetMapping("/lotes/disponiveis")
    public List<LoteDisponivelOptionResponse> listarDisponiveisFefo(
            @RequestParam(required = false) Long produtoId) {
        return estoqueService.listarDisponiveisFefo(produtoId);
    }

    @GetMapping("/lotes/ociosos")
    public List<LoteEstoqueResumoResponse> listarOciosos(
            @RequestParam(required = false) Integer diasSemMovimentacao) {
        return estoqueService.listarOciososOuInserviveis(diasSemMovimentacao);
    }

    @GetMapping("/indicadores")
    public IndicadoresEstoqueResponse indicadores() {
        return estoqueService.calcularIndicadores();
    }

    @GetMapping("/movimentacoes")
    public List<MovimentacaoResumoResponse> listarMovimentacoes(
            @RequestParam(required = false) Long loteId,
            @RequestParam(required = false) Long produtoId,
            @RequestParam(required = false) TipoMovimentacao tipo,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate dataInicio,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate dataFim) {
        return estoqueService.listarMovimentacoes(loteId, produtoId, tipo, dataInicio, dataFim);
    }

    @PostMapping("/lotes/entrada-avulsa")
    public ResponseEntity<LoteEstoqueResumoResponse> registrarEntradaAvulsa(
            @Valid @RequestBody RegistrarEntradaAvulsaRequest request) {
        LoteEstoqueResumoResponse salvo = estoqueService.registrarEntradaAvulsa(request, getAuthenticatedUserId());
        return ResponseEntity.status(HttpStatus.CREATED).body(salvo);
    }

    @PatchMapping("/lotes/{id}/situacao")
    public LoteEstoqueResumoResponse alterarSituacao(
            @PathVariable Long id,
            @Valid @RequestBody AlterarSituacaoLoteRequest request) {
        return estoqueService.alterarSituacao(id, request, getAuthenticatedUserId());
    }

    @PatchMapping("/lotes/{id}/validade")
    public LoteEstoqueResumoResponse alterarValidade(
            @PathVariable Long id,
            @Valid @RequestBody AlterarValidadeLoteRequest request) {
        return estoqueService.alterarValidade(id, request, getAuthenticatedUserId());
    }

    @PostMapping("/lotes/{id}/ajuste-inventario")
    public LoteEstoqueResumoResponse ajustarInventario(
            @PathVariable Long id,
            @Valid @RequestBody AjusteInventarioRequest request) {
        return estoqueService.ajustarInventario(id, request, getAuthenticatedUserId());
    }

    @PostMapping("/lotes/{id}/baixa-especial")
    public LoteEstoqueResumoResponse registrarBaixaEspecial(
            @PathVariable Long id,
            @Valid @RequestBody BaixaEspecialLoteRequest request) {
        return estoqueService.registrarBaixaEspecial(id, request, getAuthenticatedUserId());
    }

    private String getAuthenticatedUserId() {
        Authentication auth = SecurityContextHolder.getContext().getAuthentication();
        if (auth != null && auth.getPrincipal() instanceof Jwt jwt) {
            return jwt.getSubject();
        }
        return auth != null ? auth.getName() : "";
    }
}
