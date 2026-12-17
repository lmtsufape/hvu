package br.edu.ufape.hvu.sfar.shared.config;

import java.util.Optional;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.GrantedAuthority;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.stereotype.Component;
import org.springframework.web.servlet.HandlerInterceptor;
import br.edu.ufape.hvu.exception.types.auth.ForbiddenOperationException;
import br.edu.ufape.hvu.model.Medico;
import br.edu.ufape.hvu.repository.MedicoRepository;
import br.edu.ufape.hvu.sfar.farmaceutico.domain.Farmaceutico;
import br.edu.ufape.hvu.sfar.farmaceutico.domain.FarmaceuticoRepository;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import lombok.RequiredArgsConstructor;

/**
 * Garante que farmacêuticos inativados (ativo = false ou deleted = true)
 * e médicos removidos logicamente (deleted = true) sejam bloqueados imediatamente
 * nas rotas da SFAR mesmo enquanto o JWT do Keycloak ainda estiver vigente.
 */
@Component
@RequiredArgsConstructor
public class SfarActiveActorInterceptor implements HandlerInterceptor {

    private final FarmaceuticoRepository farmaceuticoRepository;
    private final MedicoRepository medicoRepository;

    @Override
    public boolean preHandle(
            HttpServletRequest request,
            HttpServletResponse response,
            Object handler) {
        Authentication auth = SecurityContextHolder.getContext().getAuthentication();
        if (auth == null || !auth.isAuthenticated() || !(auth.getPrincipal() instanceof Jwt jwt)) {
            return true;
        }

        String userId = jwt.getSubject();
        if (userId == null || userId.isBlank()) {
            return true;
        }

        if (hasAuthority(auth, "ROLE_FARMACEUTICO")) {
            Optional<Farmaceutico> farmaOpt = farmaceuticoRepository.findByUserId(userId);
            if (farmaOpt.isPresent()) {
                Farmaceutico farma = farmaOpt.get();
                if (!farma.isAtivo() || Boolean.TRUE.equals(farma.getDeleted())) {
                    throw new ForbiddenOperationException(
                            "Sua conta de farmacêutico está inativa. Contate a equipe da farmácia.");
                }
            }
            return true;
        }

        if (hasAuthority(auth, "ROLE_MEDICO")) {
            Medico medico = medicoRepository.findByUserId(userId);
            if (medico != null && Boolean.TRUE.equals(medico.getDeleted())) {
                throw new ForbiddenOperationException(
                        "Sua conta de médico solicitante está inativa ou removida.");
            }
        }

        return true;
    }

    private boolean hasAuthority(Authentication auth, String expected) {
        for (GrantedAuthority authority : auth.getAuthorities()) {
            if (expected.equals(authority.getAuthority())) {
                return true;
            }
        }
        return false;
    }
}
