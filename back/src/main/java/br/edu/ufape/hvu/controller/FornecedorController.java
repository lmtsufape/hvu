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
import br.edu.ufape.hvu.controller.dto.request.FornecedorRequest;
import br.edu.ufape.hvu.controller.dto.request.FornecedorStatusRequest;
import br.edu.ufape.hvu.controller.dto.response.FornecedorResponse;
import br.edu.ufape.hvu.facade.Facade;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;

@RestController
@RequestMapping("/api/v1/")
@RequiredArgsConstructor
public class FornecedorController {
    private final Facade facade;

    @PreAuthorize("hasAnyRole('SECRETARIO', 'MEDICO')")
    @GetMapping("fornecedor")
    public List<FornecedorResponse> getAllFornecedor(
            @RequestParam(required = false) String termo,
            @RequestParam(required = false) Boolean ativo) {
        return facade.pesquisarFornecedores(termo, ativo);
    }

    @PreAuthorize("hasAnyRole('SECRETARIO', 'MEDICO')")
    @GetMapping("fornecedor/{id}")
    public FornecedorResponse getFornecedorById(@PathVariable Long id) {
        return facade.findFornecedorById(id);
    }

    @PreAuthorize("hasRole('SECRETARIO')")
    @PostMapping("fornecedor")
    public ResponseEntity<FornecedorResponse> createFornecedor(@Valid @RequestBody FornecedorRequest newObj) {
        return ResponseEntity.status(HttpStatus.CREATED).body(facade.saveFornecedor(newObj));
    }

    @PreAuthorize("hasRole('SECRETARIO')")
    @PatchMapping("fornecedor/{id}")
    public FornecedorResponse updateFornecedor(
            @PathVariable Long id,
            @Valid @RequestBody FornecedorRequest obj) {
        return facade.updateFornecedor(obj, id);
    }

    @PreAuthorize("hasRole('SECRETARIO')")
    @PatchMapping("fornecedor/{id}/ativo")
    public FornecedorResponse alterarStatusFornecedor(
            @PathVariable Long id,
            @Valid @RequestBody FornecedorStatusRequest obj) {
        return facade.alterarStatusFornecedor(id, obj.getAtivo());
    }

    @PreAuthorize("hasRole('SECRETARIO')")
    @DeleteMapping("fornecedor/{id}")
    public ResponseEntity<Void> deleteFornecedor(@PathVariable Long id) {
        facade.deleteFornecedor(id);
        return ResponseEntity.noContent().build();
    }
}
