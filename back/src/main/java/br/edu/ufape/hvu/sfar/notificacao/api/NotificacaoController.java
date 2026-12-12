package br.edu.ufape.hvu.sfar.notificacao.api;

import java.util.List;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import br.edu.ufape.hvu.sfar.notificacao.application.NotificacaoService;
import br.edu.ufape.hvu.sfar.notificacao.dto.ContadorNotificacoesResponse;
import br.edu.ufape.hvu.sfar.notificacao.dto.NotificacaoResumoResponse;
import lombok.RequiredArgsConstructor;

@RestController
@RequestMapping("/api/v1/sfar/notificacoes")
@RequiredArgsConstructor
public class NotificacaoController {

    private final NotificacaoService notificacaoService;

    @GetMapping
    @PreAuthorize("hasAnyRole('MEDICO', 'FARMACEUTICO')")
    public List<NotificacaoResumoResponse> listarMinhas(
            @RequestParam(required = false, defaultValue = "TODAS") String status,
            @RequestParam(required = false) String termo,
            @RequestParam(required = false, defaultValue = "100") int limite) {
        return notificacaoService.listarMinhas(getAuthenticatedUserId(), status, termo, limite);
    }

    @GetMapping("/nao-lidas/contador")
    @PreAuthorize("hasAnyRole('MEDICO', 'FARMACEUTICO')")
    public ContadorNotificacoesResponse contarNaoLidas() {
        return notificacaoService.contarNaoLidas(getAuthenticatedUserId());
    }

    @PatchMapping("/{id}/lida")
    @PreAuthorize("hasAnyRole('MEDICO', 'FARMACEUTICO')")
    public NotificacaoResumoResponse marcarComoLida(@PathVariable Long id) {
        return notificacaoService.marcarComoLida(id, getAuthenticatedUserId());
    }

    @PatchMapping("/ler-todas")
    @PreAuthorize("hasAnyRole('MEDICO', 'FARMACEUTICO')")
    public ContadorNotificacoesResponse marcarTodasComoLidas() {
        return notificacaoService.marcarTodasComoLidas(getAuthenticatedUserId());
    }

    private String getAuthenticatedUserId() {
        Authentication auth = SecurityContextHolder.getContext().getAuthentication();
        if (auth != null && auth.getPrincipal() instanceof Jwt jwt) {
            return jwt.getSubject();
        }
        return auth != null ? auth.getName() : "";
    }
}
