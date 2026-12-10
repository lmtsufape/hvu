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
import br.edu.ufape.hvu.sfar.estoque.application.AcessoFisicoService;
import br.edu.ufape.hvu.sfar.estoque.dto.AcessoFisicoResumoResponse;
import br.edu.ufape.hvu.sfar.estoque.dto.RegistrarAcessoFisicoRequest;
import br.edu.ufape.hvu.sfar.estoque.dto.RegistrarSaidaAcessoRequest;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;

@RestController
@RequestMapping("/api/v1/sfar/acessos-fisicos")
@PreAuthorize("hasRole('FARMACEUTICO')")
@RequiredArgsConstructor
public class AcessoFisicoController {

    private final AcessoFisicoService acessoFisicoService;

    @GetMapping
    public List<AcessoFisicoResumoResponse> listar(
            @RequestParam(required = false) String termo,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate dataInicio,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate dataFim) {
        return acessoFisicoService.listar(termo, dataInicio, dataFim);
    }

    @PostMapping
    public ResponseEntity<AcessoFisicoResumoResponse> registrarEntrada(
            @Valid @RequestBody RegistrarAcessoFisicoRequest request) {
        AcessoFisicoResumoResponse salvo = acessoFisicoService.registrarEntrada(request, getAuthenticatedUserId());
        return ResponseEntity.status(HttpStatus.CREATED).body(salvo);
    }

    @PatchMapping("/{id}/saida")
    public AcessoFisicoResumoResponse registrarSaida(
            @PathVariable Long id,
            @RequestBody(required = false) @Valid RegistrarSaidaAcessoRequest request) {
        return acessoFisicoService.registrarSaida(id, request);
    }

    private String getAuthenticatedUserId() {
        Authentication auth = SecurityContextHolder.getContext().getAuthentication();
        if (auth != null && auth.getPrincipal() instanceof Jwt jwt) {
            return jwt.getSubject();
        }
        return auth != null ? auth.getName() : "";
    }
}
