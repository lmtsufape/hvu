package br.edu.ufape.hvu.sfar.configuracao.api;

import java.util.List;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import br.edu.ufape.hvu.sfar.configuracao.application.ConfiguracaoSfarService;
import br.edu.ufape.hvu.sfar.configuracao.application.RotinasSfarService;
import br.edu.ufape.hvu.sfar.configuracao.dto.AtualizarConfiguracaoSfarRequest;
import br.edu.ufape.hvu.sfar.configuracao.dto.ConfiguracaoSfarResponse;
import br.edu.ufape.hvu.sfar.configuracao.dto.CriarFeriadoSfarRequest;
import br.edu.ufape.hvu.sfar.configuracao.dto.ExecucaoRotinasResponse;
import br.edu.ufape.hvu.sfar.configuracao.dto.ExpedienteResumoResponse;
import br.edu.ufape.hvu.sfar.configuracao.dto.FeriadoSfarResponse;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;

@RestController
@RequestMapping("/api/v1/sfar/configuracoes")
@RequiredArgsConstructor
public class ConfiguracaoSfarController {

    private final ConfiguracaoSfarService configuracaoService;
    private final RotinasSfarService rotinasSfarService;

    @PreAuthorize("hasRole('FARMACEUTICO')")
    @GetMapping
    public ConfiguracaoSfarResponse buscarConfiguracao() {
        return configuracaoService.buscarConfiguracao();
    }

    @PreAuthorize("hasAnyRole('FARMACEUTICO', 'MEDICO')")
    @GetMapping("/expediente")
    public ExpedienteResumoResponse buscarResumoExpediente() {
        return configuracaoService.buscarResumoExpediente();
    }

    @PreAuthorize("hasRole('FARMACEUTICO')")
    @PutMapping
    public ConfiguracaoSfarResponse atualizarConfiguracao(
            @Valid @RequestBody AtualizarConfiguracaoSfarRequest request) {
        return configuracaoService.atualizarConfiguracao(request, obterIdSessao());
    }

    @PreAuthorize("hasRole('FARMACEUTICO')")
    @PostMapping("/restaurar-padroes")
    public ConfiguracaoSfarResponse restaurarPadroes() {
        return configuracaoService.restaurarPadroes(obterIdSessao());
    }

    @PreAuthorize("hasRole('FARMACEUTICO')")
    @GetMapping("/feriados")
    public List<FeriadoSfarResponse> listarFeriados(@RequestParam(required = false) Integer ano) {
        return configuracaoService.listarFeriados(ano);
    }

    @PreAuthorize("hasRole('FARMACEUTICO')")
    @PostMapping("/feriados")
    public ResponseEntity<FeriadoSfarResponse> cadastrarFeriado(
            @Valid @RequestBody CriarFeriadoSfarRequest request) {
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(configuracaoService.cadastrarFeriado(request, obterIdSessao()));
    }

    @PreAuthorize("hasRole('FARMACEUTICO')")
    @PutMapping("/feriados/{id}")
    public FeriadoSfarResponse atualizarFeriado(
            @PathVariable Long id,
            @Valid @RequestBody CriarFeriadoSfarRequest request) {
        return configuracaoService.atualizarFeriado(id, request, obterIdSessao());
    }

    @PreAuthorize("hasRole('FARMACEUTICO')")
    @DeleteMapping("/feriados/{id}")
    public ResponseEntity<Void> removerFeriado(@PathVariable Long id) {
        configuracaoService.removerFeriado(id);
        return ResponseEntity.noContent().build();
    }

    @PreAuthorize("hasRole('FARMACEUTICO')")
    @PostMapping("/executar-rotinas")
    public ExecucaoRotinasResponse executarRotinas() {
        return rotinasSfarService.executarTodas();
    }

    private String obterIdSessao() {
        Authentication authentication = SecurityContextHolder.getContext().getAuthentication();
        if (authentication != null && authentication.getPrincipal() instanceof Jwt jwt) {
            return jwt.getSubject();
        }
        return authentication != null ? authentication.getName() : null;
    }
}
