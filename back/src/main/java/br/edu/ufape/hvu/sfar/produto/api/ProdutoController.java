package br.edu.ufape.hvu.sfar.produto.api;

import java.util.List;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import br.edu.ufape.hvu.sfar.produto.application.ProdutoService;
import br.edu.ufape.hvu.sfar.produto.dto.AlterarStatusProdutoRequest;
import br.edu.ufape.hvu.sfar.produto.dto.AtualizarProdutoRequest;
import br.edu.ufape.hvu.sfar.produto.dto.CriarProdutoRequest;
import br.edu.ufape.hvu.sfar.produto.dto.ProdutoDetalheResponse;
import br.edu.ufape.hvu.sfar.produto.dto.ProdutoOptionResponse;
import br.edu.ufape.hvu.sfar.produto.dto.ProdutoResumoResponse;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;

@RestController
@RequestMapping("/api/v1/sfar/produtos")
@RequiredArgsConstructor
public class ProdutoController {

    private final ProdutoService produtoService;

    @PreAuthorize("hasRole('FARMACEUTICO')")
    @GetMapping
    public List<ProdutoResumoResponse> listar(
            @RequestParam(required = false) String termo,
            @RequestParam(required = false) Boolean ativo,
            @RequestParam(required = false) String categoria,
            @RequestParam(required = false) Boolean controleEspecial) {
        return produtoService.pesquisar(termo, ativo, categoria, controleEspecial);
    }

    @PreAuthorize("hasAnyRole('FARMACEUTICO', 'MEDICO')")
    @GetMapping("/opcoes")
    public List<ProdutoOptionResponse> listarOpcoes(
            @RequestParam(required = false) Boolean controleEspecial) {
        return produtoService.listarOpcoesAtivas(controleEspecial);
    }

    @PreAuthorize("hasRole('FARMACEUTICO')")
    @GetMapping("/{id}")
    public ProdutoDetalheResponse buscarPorId(@PathVariable Long id) {
        return produtoService.buscarPorId(id);
    }

    @PreAuthorize("hasRole('FARMACEUTICO')")
    @PostMapping
    public ResponseEntity<ProdutoDetalheResponse> criar(@Valid @RequestBody CriarProdutoRequest request) {
        return ResponseEntity.status(HttpStatus.CREATED).body(produtoService.criar(request));
    }

    @PreAuthorize("hasRole('FARMACEUTICO')")
    @PatchMapping("/{id}")
    public ProdutoDetalheResponse atualizar(
            @PathVariable Long id,
            @Valid @RequestBody AtualizarProdutoRequest request) {
        return produtoService.atualizar(id, request);
    }

    @PreAuthorize("hasRole('FARMACEUTICO')")
    @PatchMapping("/{id}/ativo")
    public ProdutoDetalheResponse alterarStatus(
            @PathVariable Long id,
            @Valid @RequestBody AlterarStatusProdutoRequest request) {
        return produtoService.alterarStatus(id, request.ativo());
    }

    @PreAuthorize("hasRole('FARMACEUTICO')")
    @DeleteMapping("/{id}")
    public ResponseEntity<Void> excluir(@PathVariable Long id) {
        produtoService.excluir(id);
        return ResponseEntity.noContent().build();
    }
}
