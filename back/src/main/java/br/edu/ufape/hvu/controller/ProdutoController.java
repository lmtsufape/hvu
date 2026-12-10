package br.edu.ufape.hvu.controller;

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
import br.edu.ufape.hvu.controller.dto.request.ProdutoRequest;
import br.edu.ufape.hvu.controller.dto.request.ProdutoStatusRequest;
import br.edu.ufape.hvu.controller.dto.response.ProdutoResponse;
import br.edu.ufape.hvu.facade.Facade;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;

@RestController
@RequestMapping("/api/v1/")
@RequiredArgsConstructor
public class ProdutoController {
    private final Facade facade;

    @PreAuthorize("hasAnyRole('SECRETARIO', 'MEDICO')")
    @GetMapping("produto")
    public List<ProdutoResponse> getAllProduto(
            @RequestParam(required = false) String termo,
            @RequestParam(required = false) Boolean ativo) {
        return facade.pesquisarProdutos(termo, ativo);
    }

    @PreAuthorize("hasAnyRole('SECRETARIO', 'MEDICO')")
    @GetMapping("produto/{id}")
    public ProdutoResponse getProdutoById(@PathVariable Long id) {
        return facade.findProdutoById(id);
    }

    @PreAuthorize("hasRole('SECRETARIO')")
    @PostMapping("produto")
    public ResponseEntity<ProdutoResponse> createProduto(@Valid @RequestBody ProdutoRequest newObj) {
        return ResponseEntity.status(HttpStatus.CREATED).body(facade.saveProduto(newObj));
    }

    @PreAuthorize("hasRole('SECRETARIO')")
    @PatchMapping("produto/{id}")
    public ProdutoResponse updateProduto(@PathVariable Long id, @Valid @RequestBody ProdutoRequest obj) {
        return facade.updateProduto(obj, id);
    }

    @PreAuthorize("hasRole('SECRETARIO')")
    @PatchMapping("produto/{id}/ativo")
    public ProdutoResponse alterarStatusProduto(
            @PathVariable Long id,
            @Valid @RequestBody ProdutoStatusRequest obj) {
        return facade.alterarStatusProduto(id, obj.getAtivo());
    }

    @PreAuthorize("hasRole('SECRETARIO')")
    @DeleteMapping("produto/{id}")
    public ResponseEntity<Void> deleteProduto(@PathVariable Long id) {
        facade.deleteProduto(id);
        return ResponseEntity.noContent().build();
    }
}
