package br.edu.ufape.hvu.sfar.solicitacao.api;

import java.util.List;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import br.edu.ufape.hvu.sfar.solicitacao.application.ModeloKitService;
import br.edu.ufape.hvu.sfar.solicitacao.dto.ModeloKitResponse;
import br.edu.ufape.hvu.sfar.solicitacao.dto.SalvarModeloKitRequest;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;

@RestController
@RequestMapping("/api/v1/sfar/modelos-kit")
@RequiredArgsConstructor
public class ModeloKitController {

    private final ModeloKitService modeloKitService;

    @GetMapping
    @PreAuthorize("hasAnyRole('MEDICO', 'FARMACEUTICO')")
    public List<ModeloKitResponse> listar(
            @RequestParam(required = false, defaultValue = "true") boolean apenasAtivos) {
        boolean efetivoApenasAtivos = isFarmaceutico() ? apenasAtivos : true;
        return modeloKitService.listar(efetivoApenasAtivos);
    }

    @GetMapping("/{id}")
    @PreAuthorize("hasAnyRole('MEDICO', 'FARMACEUTICO')")
    public ModeloKitResponse buscarPorId(@PathVariable Long id) {
        return modeloKitService.buscarPorId(id, !isFarmaceutico());
    }

    private boolean isFarmaceutico() {
        Authentication auth = SecurityContextHolder.getContext().getAuthentication();
        return auth != null && auth.getAuthorities().stream()
                .anyMatch(a -> "ROLE_FARMACEUTICO".equals(a.getAuthority()));
    }

    @PostMapping
    @PreAuthorize("hasRole('FARMACEUTICO')")
    public ResponseEntity<ModeloKitResponse> criar(@Valid @RequestBody SalvarModeloKitRequest request) {
        return ResponseEntity.status(HttpStatus.CREATED).body(modeloKitService.criar(request));
    }

    @PatchMapping("/{id}")
    @PreAuthorize("hasRole('FARMACEUTICO')")
    public ModeloKitResponse atualizar(
            @PathVariable Long id,
            @Valid @RequestBody SalvarModeloKitRequest request) {
        return modeloKitService.atualizar(id, request);
    }

    @PatchMapping("/{id}/ativo")
    @PreAuthorize("hasRole('FARMACEUTICO')")
    public ModeloKitResponse alterarStatus(@PathVariable Long id, @RequestParam boolean ativo) {
        return modeloKitService.alterarStatus(id, ativo);
    }

    @DeleteMapping("/{id}")
    @PreAuthorize("hasRole('FARMACEUTICO')")
    public ResponseEntity<Void> excluir(@PathVariable Long id) {
        modeloKitService.excluir(id);
        return ResponseEntity.noContent().build();
    }
}
