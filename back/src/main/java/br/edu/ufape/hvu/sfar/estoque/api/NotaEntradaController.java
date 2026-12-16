package br.edu.ufape.hvu.sfar.estoque.api;

import java.nio.charset.StandardCharsets;
import java.time.LocalDate;
import java.util.List;
import org.springframework.core.io.Resource;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.http.ContentDisposition;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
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
import org.springframework.web.bind.annotation.RequestPart;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.multipart.MultipartFile;
import br.edu.ufape.hvu.sfar.estoque.application.NotaEntradaService;
import br.edu.ufape.hvu.sfar.estoque.application.NotaEntradaService.PdfDownloadResult;
import br.edu.ufape.hvu.sfar.estoque.dto.AtualizarNotaEntradaRequest;
import br.edu.ufape.hvu.sfar.estoque.dto.NotaEntradaDetalheResponse;
import br.edu.ufape.hvu.sfar.estoque.dto.NotaEntradaResumoResponse;
import br.edu.ufape.hvu.sfar.estoque.dto.RegistrarNotaEntradaRequest;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;

@RestController
@RequestMapping("/api/v1/sfar/notas-entrada")
@PreAuthorize("hasRole('FARMACEUTICO')")
@RequiredArgsConstructor
public class NotaEntradaController {

    private final NotaEntradaService notaEntradaService;

    @GetMapping
    public List<NotaEntradaResumoResponse> listar(
            @RequestParam(required = false) String termo,
            @RequestParam(required = false) Long fornecedorId,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate dataInicio,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate dataFim) {
        return notaEntradaService.pesquisar(termo, fornecedorId, dataInicio, dataFim);
    }

    @GetMapping("/{id}")
    public NotaEntradaDetalheResponse buscarPorId(@PathVariable Long id) {
        return notaEntradaService.buscarPorId(id);
    }

    @PostMapping(consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    public ResponseEntity<NotaEntradaDetalheResponse> registrar(
            @RequestPart("dados") @Valid RegistrarNotaEntradaRequest request,
            @RequestPart(value = "arquivoPdf", required = false) MultipartFile arquivoPdf) {
        NotaEntradaDetalheResponse criada = notaEntradaService.registrar(request, arquivoPdf, getAuthenticatedUserId());
        return ResponseEntity.status(HttpStatus.CREATED).body(criada);
    }

    @PatchMapping("/{id}")
    public NotaEntradaDetalheResponse atualizarCabecalho(
            @PathVariable Long id,
            @Valid @RequestBody AtualizarNotaEntradaRequest request) {
        return notaEntradaService.atualizarCabecalho(id, request);
    }

    @PostMapping(value = "/{id}/pdf", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    public NotaEntradaDetalheResponse anexarPdf(
            @PathVariable Long id,
            @RequestPart("arquivoPdf") MultipartFile arquivoPdf) {
        return notaEntradaService.anexarPdf(id, arquivoPdf);
    }

    @GetMapping(value = "/{id}/pdf", produces = MediaType.APPLICATION_PDF_VALUE)
    public ResponseEntity<Resource> visualizarPdf(@PathVariable Long id) {
        PdfDownloadResult result = notaEntradaService.carregarPdf(id);
        ContentDisposition disposition = ContentDisposition.inline()
                .filename(result.nomeArquivo(), StandardCharsets.UTF_8)
                .build();
        return ResponseEntity.ok()
                .contentType(MediaType.APPLICATION_PDF)
                .header(HttpHeaders.CONTENT_DISPOSITION, disposition.toString())
                .body(result.resource());
    }

    private String getAuthenticatedUserId() {
        Authentication auth = SecurityContextHolder.getContext().getAuthentication();
        if (auth != null && auth.getPrincipal() instanceof Jwt jwt) {
            return jwt.getSubject();
        }
        return auth != null ? auth.getName() : "";
    }
}
