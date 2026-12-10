package br.edu.ufape.hvu.sfar.fornecedor.api;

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
import br.edu.ufape.hvu.sfar.fornecedor.application.FornecedorService;
import br.edu.ufape.hvu.sfar.fornecedor.dto.AlterarStatusFornecedorRequest;
import br.edu.ufape.hvu.sfar.fornecedor.dto.AtualizarFornecedorRequest;
import br.edu.ufape.hvu.sfar.fornecedor.dto.CriarFornecedorRequest;
import br.edu.ufape.hvu.sfar.fornecedor.dto.FornecedorDetalheResponse;
import br.edu.ufape.hvu.sfar.fornecedor.dto.FornecedorOptionResponse;
import br.edu.ufape.hvu.sfar.fornecedor.dto.FornecedorResumoResponse;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;

@RestController
@RequestMapping("/api/v1/sfar/fornecedores")
@RequiredArgsConstructor
public class FornecedorController {

    private final FornecedorService fornecedorService;

    @PreAuthorize("hasRole('FARMACEUTICO')")
    @GetMapping
    public List<FornecedorResumoResponse> listar(
            @RequestParam(required = false) String termo,
            @RequestParam(required = false) Boolean ativo) {
        return fornecedorService.pesquisar(termo, ativo);
    }

    @PreAuthorize("hasRole('FARMACEUTICO')")
    @GetMapping("/opcoes")
    public List<FornecedorOptionResponse> listarOpcoes() {
        return fornecedorService.listarOpcoesAtivas();
    }

    @PreAuthorize("hasRole('FARMACEUTICO')")
    @GetMapping("/{id}")
    public FornecedorDetalheResponse buscarPorId(@PathVariable Long id) {
        return fornecedorService.buscarPorId(id);
    }

    @PreAuthorize("hasRole('FARMACEUTICO')")
    @PostMapping
    public ResponseEntity<FornecedorDetalheResponse> criar(@Valid @RequestBody CriarFornecedorRequest request) {
        return ResponseEntity.status(HttpStatus.CREATED).body(fornecedorService.criar(request));
    }

    @PreAuthorize("hasRole('FARMACEUTICO')")
    @PatchMapping("/{id}")
    public FornecedorDetalheResponse atualizar(
            @PathVariable Long id,
            @Valid @RequestBody AtualizarFornecedorRequest request) {
        return fornecedorService.atualizar(id, request);
    }

    @PreAuthorize("hasRole('FARMACEUTICO')")
    @PatchMapping("/{id}/ativo")
    public FornecedorDetalheResponse alterarStatus(
            @PathVariable Long id,
            @Valid @RequestBody AlterarStatusFornecedorRequest request) {
        return fornecedorService.alterarStatus(id, request.ativo());
    }

    @PreAuthorize("hasRole('FARMACEUTICO')")
    @DeleteMapping("/{id}")
    public ResponseEntity<Void> excluir(@PathVariable Long id) {
        fornecedorService.excluir(id);
        return ResponseEntity.noContent().build();
    }
}
