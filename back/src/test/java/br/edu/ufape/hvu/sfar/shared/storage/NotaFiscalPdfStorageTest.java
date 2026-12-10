package br.edu.ufape.hvu.sfar.shared.storage;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import java.nio.charset.StandardCharsets;
import java.nio.file.Path;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.springframework.core.io.Resource;
import org.springframework.mock.web.MockMultipartFile;
import br.edu.ufape.hvu.exception.ResourceNotFoundException;
import br.edu.ufape.hvu.sfar.shared.domain.SfarDomainException;

class NotaFiscalPdfStorageTest {

    @TempDir
    Path tempDir;

    private NotaFiscalPdfStorage storage;

    @BeforeEach
    void setUp() {
        storage = new NotaFiscalPdfStorage(tempDir.toString());
    }

    @Test
    void deveSalvarCarregarEExcluirPdfValido() throws Exception {
        byte[] conteudo = "%PDF-1.4\n%conteudo de teste\n%%EOF".getBytes(StandardCharsets.US_ASCII);
        MockMultipartFile file = new MockMultipartFile(
                "arquivoPdf", "nota-fiscal-001.pdf", "application/pdf", conteudo);

        NotaFiscalPdfStorage.PdfArmazenado salvo = storage.salvar(file);

        assertThat(salvo.caminhoRelativo()).endsWith(".pdf");
        assertThat(salvo.nomeOriginal()).isEqualTo("nota-fiscal-001.pdf");

        Resource resource = storage.carregar(salvo.caminhoRelativo());
        assertThat(resource.exists()).isTrue();
        assertThat(resource.getContentAsByteArray()).isEqualTo(conteudo);

        storage.excluirSilenciosamente(salvo.caminhoRelativo());
        assertThatThrownBy(() -> storage.carregar(salvo.caminhoRelativo()))
                .isInstanceOf(ResourceNotFoundException.class);
    }

    @Test
    void deveRejeitarExtensaoDiferenteDePdf() {
        MockMultipartFile file = new MockMultipartFile(
                "arquivoPdf", "nota.txt", "text/plain", "%PDF-1.4".getBytes(StandardCharsets.US_ASCII));

        assertThatThrownBy(() -> storage.salvar(file))
                .isInstanceOf(SfarDomainException.class)
                .hasMessageContaining(".pdf");
    }

    @Test
    void deveRejeitarAssinaturaBinariaInvalidaMesmoComExtensaoPdf() {
        MockMultipartFile file = new MockMultipartFile(
                "arquivoPdf", "falso.pdf", "application/pdf", "NAO_EH_PDF".getBytes(StandardCharsets.US_ASCII));

        assertThatThrownBy(() -> storage.salvar(file))
                .isInstanceOf(SfarDomainException.class)
                .hasMessageContaining("PDF válido");
    }

    @Test
    void deveRejeitarArquivoMaiorQue10Mb() {
        byte[] oversized = new byte[(int) NotaFiscalPdfStorage.MAX_PDF_BYTES + 10];
        oversized[0] = '%';
        oversized[1] = 'P';
        oversized[2] = 'D';
        oversized[3] = 'F';
        oversized[4] = '-';
        MockMultipartFile file = new MockMultipartFile(
                "arquivoPdf", "grande.pdf", "application/pdf", oversized);

        assertThatThrownBy(() -> storage.salvar(file))
                .isInstanceOf(SfarDomainException.class)
                .hasMessageContaining("10 MB");
    }

    @Test
    void deveBloquearPathTraversalAoCarregar() {
        assertThatThrownBy(() -> storage.carregar("../../etc/passwd"))
                .isInstanceOf(SfarDomainException.class)
                .hasMessageContaining("inválido");
    }
}
