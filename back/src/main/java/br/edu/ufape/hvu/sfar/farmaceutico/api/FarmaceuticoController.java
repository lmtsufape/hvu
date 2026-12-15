package br.edu.ufape.hvu.sfar.farmaceutico.api;

import java.util.List;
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
import org.springframework.web.bind.annotation.RestController;
import br.edu.ufape.hvu.sfar.farmaceutico.application.FarmaceuticoService;
import br.edu.ufape.hvu.sfar.farmaceutico.dto.AlterarStatusFarmaceuticoRequest;
import br.edu.ufape.hvu.sfar.farmaceutico.dto.AtualizarFarmaceuticoRequest;
import br.edu.ufape.hvu.sfar.farmaceutico.dto.CompletarPrimeiroAcessoFarmaceuticoRequest;
import br.edu.ufape.hvu.sfar.farmaceutico.dto.CriarFarmaceuticoRequest;
import br.edu.ufape.hvu.sfar.farmaceutico.dto.FarmaceuticoPerfilResponse;
import br.edu.ufape.hvu.sfar.farmaceutico.dto.FarmaceuticoResumoResponse;
import br.edu.ufape.hvu.sfar.shared.dto.RedefinirSenhaRequest;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;

@RestController
@RequestMapping("/api/v1/sfar/farmaceuticos")
@RequiredArgsConstructor
public class FarmaceuticoController {

    private final FarmaceuticoService farmaceuticoService;

    @PreAuthorize("hasRole('FARMACEUTICO')")
    @GetMapping("/me")
    public FarmaceuticoPerfilResponse buscarMeuPerfil() {
        return farmaceuticoService.buscarMeuPerfil(obterIdSessao());
    }

    @PreAuthorize("hasRole('FARMACEUTICO')")
    @PostMapping("/primeiro-acesso")
    public ResponseEntity<FarmaceuticoPerfilResponse> completarPrimeiroAcesso(
            @Valid @RequestBody CompletarPrimeiroAcessoFarmaceuticoRequest request) {
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(farmaceuticoService.completarPrimeiroAcesso(obterIdSessao(), obterEmailSessao(), request));
    }

    @PreAuthorize("hasRole('FARMACEUTICO')")
    @GetMapping
    public List<FarmaceuticoResumoResponse> listar() {
        return farmaceuticoService.listarAtivos();
    }

    @PreAuthorize("hasRole('FARMACEUTICO')")
    @GetMapping("/{id}")
    public FarmaceuticoPerfilResponse buscarPorId(@PathVariable Long id) {
        return farmaceuticoService.buscarPorId(id);
    }

    @PreAuthorize("hasRole('FARMACEUTICO')")
    @PostMapping
    public ResponseEntity<FarmaceuticoPerfilResponse> cadastrar(@Valid @RequestBody CriarFarmaceuticoRequest request) {
        return ResponseEntity.status(HttpStatus.CREATED).body(farmaceuticoService.cadastrar(request));
    }

    @PreAuthorize("hasRole('FARMACEUTICO')")
    @PatchMapping("/{id}")
    public FarmaceuticoPerfilResponse atualizar(
            @PathVariable Long id,
            @Valid @RequestBody AtualizarFarmaceuticoRequest request) {
        return farmaceuticoService.atualizar(id, request);
    }

    @PreAuthorize("hasRole('FARMACEUTICO')")
    @PatchMapping("/{id}/ativo")
    public FarmaceuticoPerfilResponse alterarStatus(
            @PathVariable Long id,
            @Valid @RequestBody AlterarStatusFarmaceuticoRequest request) {
        return farmaceuticoService.alterarStatus(id, request.ativo(), obterIdSessao());
    }

    @PreAuthorize("hasRole('FARMACEUTICO')")
    @PostMapping("/{id}/redefinir-senha")
    public ResponseEntity<Void> redefinirSenha(
            @PathVariable Long id,
            @Valid @RequestBody RedefinirSenhaRequest request) {
        farmaceuticoService.redefinirSenha(id, request.novaSenha());
        return ResponseEntity.noContent().build();
    }

    private String obterIdSessao() {
        Authentication authentication = SecurityContextHolder.getContext().getAuthentication();
        if (authentication != null && authentication.getPrincipal() instanceof Jwt jwt) {
            return jwt.getSubject();
        }
        return authentication != null ? authentication.getName() : null;
    }

    private String obterEmailSessao() {
        Authentication authentication = SecurityContextHolder.getContext().getAuthentication();
        if (authentication != null && authentication.getPrincipal() instanceof Jwt jwt) {
            return jwt.getClaimAsString("email");
        }
        return null;
    }
}
