package br.edu.ufape.hvu.sfar.solicitacao.api;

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
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import br.edu.ufape.hvu.sfar.shared.integration.AnimalResumoSfar;
import br.edu.ufape.hvu.sfar.shared.integration.MedicoResumoSfar;
import br.edu.ufape.hvu.sfar.solicitacao.application.SolicitacaoService;
import br.edu.ufape.hvu.sfar.solicitacao.domain.CategoriaSolicitacao;
import br.edu.ufape.hvu.sfar.solicitacao.domain.StatusSolicitacao;
import br.edu.ufape.hvu.sfar.solicitacao.dto.AbrirKitCirurgicoRequest;
import br.edu.ufape.hvu.sfar.solicitacao.dto.AbrirSolicitacaoContingenciaRequest;
import br.edu.ufape.hvu.sfar.solicitacao.dto.AbrirSolicitacaoControladoRequest;
import br.edu.ufape.hvu.sfar.solicitacao.dto.AbrirSolicitacaoGeralRequest;
import br.edu.ufape.hvu.sfar.solicitacao.dto.AutorizarUrgenciaKitRequest;
import br.edu.ufape.hvu.sfar.solicitacao.dto.CancelarSolicitacaoRequest;
import br.edu.ufape.hvu.sfar.solicitacao.dto.ConferirDevolucaoRequest;
import br.edu.ufape.hvu.sfar.solicitacao.dto.ConfirmarEntregaRequest;
import br.edu.ufape.hvu.sfar.solicitacao.dto.DispensarSolicitacaoRequest;
import br.edu.ufape.hvu.sfar.solicitacao.dto.ExpedienteStatusResponse;
import br.edu.ufape.hvu.sfar.solicitacao.dto.IndicadoresSolicitacaoResponse;
import br.edu.ufape.hvu.sfar.solicitacao.dto.IniciarAnaliseRequest;
import br.edu.ufape.hvu.sfar.solicitacao.dto.ProrrogarDevolucaoKitRequest;
import br.edu.ufape.hvu.sfar.solicitacao.dto.ProrrogarRetiradaRequest;
import br.edu.ufape.hvu.sfar.solicitacao.dto.RegistrarDevolucaoMedicoRequest;
import br.edu.ufape.hvu.sfar.solicitacao.dto.RegularizarContingenciaRequest;
import br.edu.ufape.hvu.sfar.solicitacao.dto.ReservarKitRequest;
import br.edu.ufape.hvu.sfar.solicitacao.dto.RestricoesMedicoResponse;
import br.edu.ufape.hvu.sfar.solicitacao.dto.SolicitacaoDetalheResponse;
import br.edu.ufape.hvu.sfar.solicitacao.dto.SolicitacaoDevolvivelResponse;
import br.edu.ufape.hvu.sfar.solicitacao.dto.SolicitacaoResumoResponse;
import br.edu.ufape.hvu.sfar.solicitacao.dto.UltimaSolicitacaoRepetirResponse;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;

@RestController
@RequestMapping("/api/v1/sfar/solicitacoes")
@RequiredArgsConstructor
public class SolicitacaoController {

    private final SolicitacaoService solicitacaoService;

    @GetMapping("/expediente")
    @PreAuthorize("hasAnyRole('MEDICO', 'FARMACEUTICO')")
    public ExpedienteStatusResponse statusExpediente() {
        return solicitacaoService.obterStatusExpediente();
    }

    @GetMapping("/animais")
    @PreAuthorize("hasAnyRole('MEDICO', 'FARMACEUTICO')")
    public List<AnimalResumoSfar> pesquisarAnimais(@RequestParam(required = false) String termo) {
        return solicitacaoService.pesquisarAnimais(termo);
    }

    @GetMapping("/medicos")
    @PreAuthorize("hasRole('FARMACEUTICO')")
    public List<MedicoResumoSfar> listarMedicos() {
        return solicitacaoService.listarMedicos();
    }

    @GetMapping("/setores")
    @PreAuthorize("hasAnyRole('MEDICO', 'FARMACEUTICO')")
    public List<String> listarSetores() {
        return solicitacaoService.listarSetoresUtilizados();
    }

    @GetMapping("/medicos/{medicoId}/restricoes")
    @PreAuthorize("hasRole('FARMACEUTICO')")
    public RestricoesMedicoResponse consultarRestricoesPorMedico(@PathVariable Long medicoId) {
        return solicitacaoService.consultarRestricoesPorMedicoId(medicoId);
    }

    @GetMapping("/indicadores")
    @PreAuthorize("hasRole('FARMACEUTICO')")
    public IndicadoresSolicitacaoResponse indicadores() {
        return solicitacaoService.calcularIndicadores();
    }

    @GetMapping("/minhas/restricoes")
    @PreAuthorize("hasRole('MEDICO')")
    public RestricoesMedicoResponse consultarRestricoesMedico() {
        return solicitacaoService.consultarRestricoesMedico(getAuthenticatedUserId());
    }

    @GetMapping("/minhas/devolviveis")
    @PreAuthorize("hasRole('MEDICO')")
    public List<SolicitacaoDevolvivelResponse> listarDevolviveisMedico() {
        return solicitacaoService.listarDevolviveisMedico(getAuthenticatedUserId());
    }

    @GetMapping("/minhas")
    @PreAuthorize("hasRole('MEDICO')")
    public List<SolicitacaoResumoResponse> listarMinhas(
            @RequestParam(required = false) String termo,
            @RequestParam(required = false) CategoriaSolicitacao categoria,
            @RequestParam(required = false) StatusSolicitacao status,
            @RequestParam(required = false) String setor,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate dataInicio,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate dataFim,
            @RequestParam(required = false, defaultValue = "false") boolean somenteContingencia,
            @RequestParam(required = false, defaultValue = "false") boolean somenteDevolucoes) {
        return solicitacaoService.listarMinhas(
                getAuthenticatedUserId(), termo, categoria, status, setor, dataInicio, dataFim,
                somenteContingencia, somenteDevolucoes);
    }

    @GetMapping("/minhas/ultima")
    @PreAuthorize("hasRole('MEDICO')")
    public UltimaSolicitacaoRepetirResponse buscarUltimaParaRepetir(
            @RequestParam(required = false, defaultValue = "GERAL") CategoriaSolicitacao categoria) {
        return solicitacaoService.buscarUltimaParaRepetir(getAuthenticatedUserId(), categoria);
    }

    @GetMapping("/minhas/{id}")
    @PreAuthorize("hasRole('MEDICO')")
    public SolicitacaoDetalheResponse buscarDetalheMedico(@PathVariable Long id) {
        return solicitacaoService.buscarDetalheParaMedico(id, getAuthenticatedUserId());
    }

    @PostMapping("/geral")
    @PreAuthorize("hasRole('MEDICO')")
    public ResponseEntity<SolicitacaoDetalheResponse> abrirSolicitacaoGeral(
            @Valid @RequestBody AbrirSolicitacaoGeralRequest request) {
        SolicitacaoDetalheResponse criada = solicitacaoService.abrirSolicitacaoGeral(request, getAuthenticatedUserId());
        return ResponseEntity.status(HttpStatus.CREATED).body(criada);
    }

    @PostMapping("/controlados")
    @PreAuthorize("hasRole('MEDICO')")
    public ResponseEntity<SolicitacaoDetalheResponse> abrirSolicitacaoControlados(
            @Valid @RequestBody AbrirSolicitacaoControladoRequest request) {
        SolicitacaoDetalheResponse criada = solicitacaoService.abrirSolicitacaoControlados(request, getAuthenticatedUserId());
        return ResponseEntity.status(HttpStatus.CREATED).body(criada);
    }

    @PostMapping("/contingencia")
    @PreAuthorize("hasAnyRole('MEDICO', 'FARMACEUTICO')")
    public ResponseEntity<SolicitacaoDetalheResponse> abrirSolicitacaoContingencia(
            @Valid @RequestBody AbrirSolicitacaoContingenciaRequest request) {
        SolicitacaoDetalheResponse criada = solicitacaoService.abrirSolicitacaoContingencia(
                request, getAuthenticatedUserId(), isFarmaceutico());
        return ResponseEntity.status(HttpStatus.CREATED).body(criada);
    }

    @PostMapping("/kit-cirurgico")
    @PreAuthorize("hasRole('MEDICO')")
    public ResponseEntity<SolicitacaoDetalheResponse> abrirKitCirurgico(
            @Valid @RequestBody AbrirKitCirurgicoRequest request) {
        SolicitacaoDetalheResponse criada = solicitacaoService.abrirKitCirurgico(request, getAuthenticatedUserId());
        return ResponseEntity.status(HttpStatus.CREATED).body(criada);
    }

    @PostMapping("/{id}/regularizar-contingencia")
    @PreAuthorize("hasRole('FARMACEUTICO')")
    public SolicitacaoDetalheResponse regularizarContingencia(
            @PathVariable Long id,
            @Valid @RequestBody RegularizarContingenciaRequest request) {
        return solicitacaoService.regularizarContingencia(id, request, getAuthenticatedUserId(), true);
    }

    @PostMapping("/{id}/registrar-devolucao")
    @PreAuthorize("hasRole('MEDICO')")
    public SolicitacaoDetalheResponse registrarDevolucaoPeloMedico(
            @PathVariable Long id,
            @Valid @RequestBody RegistrarDevolucaoMedicoRequest request) {
        return solicitacaoService.registrarDevolucaoPeloMedico(id, request, getAuthenticatedUserId());
    }

    @PostMapping("/{id}/confirmar-recebimento")
    @PreAuthorize("hasRole('MEDICO')")
    public SolicitacaoDetalheResponse confirmarRecebimento(
            @PathVariable Long id,
            @RequestBody(required = false) @Valid ConfirmarEntregaRequest request) {
        return solicitacaoService.confirmarRecebimento(id, request, getAuthenticatedUserId());
    }

    @PostMapping("/{id}/cancelar-medico")
    @PreAuthorize("hasRole('MEDICO')")
    public SolicitacaoDetalheResponse cancelarPeloMedico(
            @PathVariable Long id,
            @Valid @RequestBody CancelarSolicitacaoRequest request) {
        return solicitacaoService.cancelarPeloMedico(id, request, getAuthenticatedUserId());
    }

    @GetMapping
    @PreAuthorize("hasRole('FARMACEUTICO')")
    public List<SolicitacaoResumoResponse> listarTodas(
            @RequestParam(required = false) String termo,
            @RequestParam(required = false) Long medicoId,
            @RequestParam(required = false) CategoriaSolicitacao categoria,
            @RequestParam(required = false) StatusSolicitacao status,
            @RequestParam(required = false) String setor,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate dataInicio,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate dataFim,
            @RequestParam(required = false, defaultValue = "false") boolean somenteContingencia,
            @RequestParam(required = false, defaultValue = "false") boolean somenteDevolucoes) {
        return solicitacaoService.listarTodas(
                termo, medicoId, categoria, status, setor, dataInicio, dataFim, somenteContingencia, somenteDevolucoes);
    }

    @GetMapping("/{id}")
    @PreAuthorize("hasRole('FARMACEUTICO')")
    public SolicitacaoDetalheResponse buscarDetalheFarmaceutico(@PathVariable Long id) {
        return solicitacaoService.buscarDetalheParaFarmaceutico(id);
    }

    @PostMapping("/{id}/iniciar-analise")
    @PreAuthorize("hasRole('FARMACEUTICO')")
    public SolicitacaoDetalheResponse iniciarAnalise(
            @PathVariable Long id,
            @RequestBody(required = false) @Valid IniciarAnaliseRequest request) {
        return solicitacaoService.iniciarAnalise(id, request, getAuthenticatedUserId());
    }

    @PostMapping("/{id}/autorizar-urgencia-kit")
    @PreAuthorize("hasRole('FARMACEUTICO')")
    public SolicitacaoDetalheResponse autorizarUrgenciaKit(
            @PathVariable Long id,
            @RequestBody(required = false) @Valid AutorizarUrgenciaKitRequest request) {
        return solicitacaoService.autorizarUrgenciaKit(id, request, getAuthenticatedUserId());
    }

    @PostMapping("/{id}/reservar-kit")
    @PreAuthorize("hasRole('FARMACEUTICO')")
    public SolicitacaoDetalheResponse reservarKit(
            @PathVariable Long id,
            @Valid @RequestBody ReservarKitRequest request) {
        return solicitacaoService.reservarKit(id, request, getAuthenticatedUserId());
    }

    @PostMapping("/{id}/liberar-reserva")
    @PreAuthorize("hasRole('FARMACEUTICO')")
    public SolicitacaoDetalheResponse liberarReservasKit(@PathVariable Long id) {
        return solicitacaoService.liberarReservasKit(id, getAuthenticatedUserId());
    }

    @PostMapping("/{id}/dispensar")
    @PreAuthorize("hasRole('FARMACEUTICO')")
    public SolicitacaoDetalheResponse dispensar(
            @PathVariable Long id,
            @Valid @RequestBody DispensarSolicitacaoRequest request) {
        return solicitacaoService.dispensarItens(id, request, getAuthenticatedUserId());
    }

    @PostMapping("/{id}/prorrogar-retirada")
    @PreAuthorize("hasRole('FARMACEUTICO')")
    public SolicitacaoDetalheResponse prorrogarRetirada(
            @PathVariable Long id,
            @Valid @RequestBody ProrrogarRetiradaRequest request) {
        return solicitacaoService.prorrogarRetirada(id, request, getAuthenticatedUserId());
    }

    @PostMapping("/{id}/prorrogar-devolucao-kit")
    @PreAuthorize("hasRole('FARMACEUTICO')")
    public SolicitacaoDetalheResponse prorrogarDevolucaoKit(
            @PathVariable Long id,
            @Valid @RequestBody ProrrogarDevolucaoKitRequest request) {
        return solicitacaoService.prorrogarDevolucaoKit(id, request, getAuthenticatedUserId());
    }

    @PostMapping("/{id}/confirmar-entrega")
    @PreAuthorize("hasRole('FARMACEUTICO')")
    public SolicitacaoDetalheResponse confirmarEntrega(
            @PathVariable Long id,
            @RequestBody(required = false) @Valid ConfirmarEntregaRequest request) {
        return solicitacaoService.confirmarEntrega(id, request, getAuthenticatedUserId());
    }

    @PostMapping("/{id}/conferir-devolucao")
    @PreAuthorize("hasRole('FARMACEUTICO')")
    public SolicitacaoDetalheResponse conferirDevolucao(
            @PathVariable Long id,
            @Valid @RequestBody ConferirDevolucaoRequest request) {
        return solicitacaoService.conferirDevolucao(id, request, getAuthenticatedUserId());
    }

    @PostMapping("/{id}/cancelar-farmaceutico")
    @PreAuthorize("hasRole('FARMACEUTICO')")
    public SolicitacaoDetalheResponse cancelarPeloFarmaceutico(
            @PathVariable Long id,
            @Valid @RequestBody CancelarSolicitacaoRequest request) {
        return solicitacaoService.cancelarPeloFarmaceutico(id, request, getAuthenticatedUserId());
    }

    private String getAuthenticatedUserId() {
        Authentication auth = SecurityContextHolder.getContext().getAuthentication();
        if (auth != null && auth.getPrincipal() instanceof Jwt jwt) {
            return jwt.getSubject();
        }
        return auth != null ? auth.getName() : "";
    }

    private boolean isFarmaceutico() {
        Authentication auth = SecurityContextHolder.getContext().getAuthentication();
        if (auth == null) {
            return false;
        }
        return auth.getAuthorities().stream()
                .anyMatch(a -> "ROLE_FARMACEUTICO".equalsIgnoreCase(a.getAuthority()));
    }
}
