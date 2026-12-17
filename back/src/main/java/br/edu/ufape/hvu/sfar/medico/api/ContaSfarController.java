package br.edu.ufape.hvu.sfar.medico.api;

import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import br.edu.ufape.hvu.sfar.farmaceutico.domain.FarmaceuticoRepository;
import br.edu.ufape.hvu.sfar.medico.application.MedicoSfarService;
import br.edu.ufape.hvu.sfar.medico.dto.EscopoContaSfarResponse;
import br.edu.ufape.hvu.sfar.shared.domain.SfarDomainException;
import br.edu.ufape.hvu.sfar.shared.dto.AlterarPropriaSenhaRequest;
import br.edu.ufape.hvu.sfar.shared.integration.KeycloakFarmaciaPort;
import br.edu.ufape.hvu.sfar.shared.integration.MedicoLookupPort;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;

@RestController
@RequestMapping("/api/v1/sfar/conta")
@RequiredArgsConstructor
public class ContaSfarController {

    private final KeycloakFarmaciaPort keycloakFarmaciaPort;
    private final FarmaceuticoRepository farmaceuticoRepository;
    private final MedicoLookupPort medicoLookupPort;
    private final MedicoSfarService medicoSfarService;

    @PreAuthorize("hasAnyRole('FARMACEUTICO', 'MEDICO')")
    @GetMapping("/escopo")
    public EscopoContaSfarResponse consultarEscopoAcesso() {
        boolean somenteFarmacia = medicoSfarService.isSomenteFarmaciaPorUserId(obterIdSessao());
        return new EscopoContaSfarResponse(somenteFarmacia);
    }

    @PreAuthorize("hasAnyRole('FARMACEUTICO', 'MEDICO')")
    @PostMapping("/alterar-senha")
    public ResponseEntity<Void> alterarMinhaSenha(@Valid @RequestBody AlterarPropriaSenhaRequest request) {
        String userId = obterIdSessao();
        if (userId == null || userId.isBlank()) {
            throw new SfarDomainException("Sessão de usuário inválida.");
        }
        if (request.senhaAtual().equals(request.novaSenha())) {
            throw new SfarDomainException("A nova senha deve ser diferente da senha atual.");
        }

        String identificador = resolverIdentificadorLogin(userId);
        keycloakFarmaciaPort.validarSenhaAtual(identificador, request.senhaAtual());
        keycloakFarmaciaPort.redefinirSenhaUsuario(userId, request.novaSenha());
        return ResponseEntity.noContent().build();
    }

    private String resolverIdentificadorLogin(String userId) {
        // Prioriza o e-mail/CPF atual persistido no banco para evitar falha quando o e-mail
        // foi atualizado recentemente enquanto o JWT ainda carrega o claim antigo.
        String doBanco = farmaceuticoRepository.findByUserId(userId)
                .map(f -> f.getEmail() != null && !f.getEmail().isBlank() ? f.getEmail().trim() : f.getCpf())
                .or(() -> medicoLookupPort.buscarEntidadePorUserId(userId)
                        .map(m -> m.getEmail() != null && !m.getEmail().isBlank() ? m.getEmail().trim() : m.getCpf()))
                .filter(v -> v != null && !v.isBlank())
                .orElse(null);
        if (doBanco != null) {
            return doBanco;
        }

        Authentication auth = SecurityContextHolder.getContext().getAuthentication();
        if (auth != null && auth.getPrincipal() instanceof Jwt jwt) {
            String email = jwt.getClaimAsString("email");
            if (email != null && !email.isBlank()) {
                return email.trim();
            }
            String username = jwt.getClaimAsString("preferred_username");
            if (username != null && !username.isBlank()) {
                return username.trim();
            }
        }

        throw new SfarDomainException("Não foi possível identificar a conta do usuário autenticado.");
    }

    private String obterIdSessao() {
        Authentication authentication = SecurityContextHolder.getContext().getAuthentication();
        if (authentication != null && authentication.getPrincipal() instanceof Jwt jwt) {
            return jwt.getSubject();
        }
        return authentication != null ? authentication.getName() : null;
    }
}
