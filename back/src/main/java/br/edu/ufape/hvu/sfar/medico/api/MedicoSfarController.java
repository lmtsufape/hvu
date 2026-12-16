package br.edu.ufape.hvu.sfar.medico.api;

import java.util.List;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import br.edu.ufape.hvu.sfar.medico.application.MedicoSfarService;
import br.edu.ufape.hvu.sfar.medico.dto.AlterarEscopoAcessoMedicoRequest;
import br.edu.ufape.hvu.sfar.medico.dto.CriarMedicoSfarRequest;
import br.edu.ufape.hvu.sfar.medico.dto.MedicoSfarResumoResponse;
import br.edu.ufape.hvu.sfar.shared.dto.RedefinirSenhaRequest;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;

@RestController
@RequestMapping("/api/v1/sfar/medicos")
@RequiredArgsConstructor
public class MedicoSfarController {

    private final MedicoSfarService medicoSfarService;

    @PreAuthorize("hasRole('FARMACEUTICO')")
    @GetMapping
    public List<MedicoSfarResumoResponse> listar(@RequestParam(required = false) String termo) {
        return medicoSfarService.listar(termo);
    }

    @PreAuthorize("hasRole('FARMACEUTICO')")
    @PostMapping
    public ResponseEntity<MedicoSfarResumoResponse> cadastrar(@Valid @RequestBody CriarMedicoSfarRequest request) {
        return ResponseEntity.status(HttpStatus.CREATED).body(medicoSfarService.cadastrar(request));
    }

    @PreAuthorize("hasRole('FARMACEUTICO')")
    @PatchMapping("/{id}/escopo-acesso")
    public MedicoSfarResumoResponse alterarEscopoAcesso(
            @PathVariable Long id,
            @Valid @RequestBody AlterarEscopoAcessoMedicoRequest request) {
        return medicoSfarService.alterarEscopoAcesso(id, request.somenteFarmacia());
    }

    @PreAuthorize("hasRole('FARMACEUTICO')")
    @PostMapping("/{id}/redefinir-senha")
    public ResponseEntity<Void> redefinirSenha(
            @PathVariable Long id,
            @Valid @RequestBody RedefinirSenhaRequest request) {
        medicoSfarService.redefinirSenha(id, request.novaSenha());
        return ResponseEntity.noContent().build();
    }
}
