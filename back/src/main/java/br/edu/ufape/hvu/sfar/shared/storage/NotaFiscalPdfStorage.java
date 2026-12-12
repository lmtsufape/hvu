package br.edu.ufape.hvu.sfar.shared.storage;

import java.io.IOException;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.nio.file.StandardCopyOption;
import java.time.LocalDate;
import java.util.Locale;
import java.util.UUID;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.core.io.Resource;
import org.springframework.core.io.UrlResource;
import org.springframework.stereotype.Component;
import org.springframework.web.multipart.MultipartFile;
import br.edu.ufape.hvu.exception.ResourceNotFoundException;
import br.edu.ufape.hvu.sfar.shared.domain.SfarDomainException;

@Component
public class NotaFiscalPdfStorage {

    private static final Logger log = LoggerFactory.getLogger(NotaFiscalPdfStorage.class);
    public static final long MAX_PDF_BYTES = 10L * 1024L * 1024L;
    private static final byte[] PDF_MAGIC = "%PDF-".getBytes(StandardCharsets.US_ASCII);

    private final Path baseDir;

    public NotaFiscalPdfStorage(
            @Value("${sfar.storage.nf-dir:./data/sfar/notas-fiscais}") String storageDir) {
        this.baseDir = Paths.get(storageDir).toAbsolutePath().normalize();
    }

    public PdfArmazenado salvar(MultipartFile arquivo) {
        if (arquivo == null || arquivo.isEmpty()) {
            throw new SfarDomainException("Selecione um arquivo PDF válido para a nota fiscal.");
        }
        if (arquivo.getSize() > MAX_PDF_BYTES) {
            throw new SfarDomainException("O arquivo PDF da nota fiscal excede o limite máximo de 10 MB.");
        }

        String nomeOriginal = sanitizarNomeOriginal(arquivo.getOriginalFilename());
        if (!nomeOriginal.toLowerCase(Locale.ROOT).endsWith(".pdf")) {
            throw new SfarDomainException("Apenas arquivos com extensão .pdf são aceitos para a nota fiscal.");
        }

        String contentType = arquivo.getContentType();
        if (contentType != null && !contentType.isBlank()
                && !contentType.equalsIgnoreCase("application/pdf")
                && !contentType.equalsIgnoreCase("application/x-pdf")
                && !contentType.equalsIgnoreCase("application/octet-stream")) {
            throw new SfarDomainException("Tipo de arquivo inválido. Envie a nota fiscal em formato PDF.");
        }

        validarAssinaturaPdf(arquivo);

        LocalDate hoje = LocalDate.now();
        String subpasta = String.format("%04d/%02d", hoje.getYear(), hoje.getMonthValue());
        String nomeArquivoSeguro = UUID.randomUUID() + ".pdf";
        String caminhoRelativo = subpasta + "/" + nomeArquivoSeguro;

        Path destino = resolverSeguro(caminhoRelativo);
        try {
            Files.createDirectories(destino.getParent());
            try (InputStream in = arquivo.getInputStream()) {
                Files.copy(in, destino, StandardCopyOption.REPLACE_EXISTING);
            }
            return new PdfArmazenado(caminhoRelativo, nomeOriginal);
        } catch (IOException ex) {
            throw new SfarDomainException("Não foi possível armazenar o PDF da nota fiscal no servidor.");
        }
    }

    public Resource carregar(String caminhoRelativo) {
        if (caminhoRelativo == null || caminhoRelativo.isBlank()) {
            throw new ResourceNotFoundException("PDF da Nota Fiscal", "caminho", "vazio");
        }
        Path alvo = resolverSeguro(caminhoRelativo);
        if (!Files.exists(alvo) || !Files.isRegularFile(alvo)) {
            throw new ResourceNotFoundException("PDF da Nota Fiscal", "caminho", caminhoRelativo);
        }
        try {
            return new UrlResource(alvo.toUri());
        } catch (IOException ex) {
            throw new SfarDomainException("Erro ao carregar o PDF da nota fiscal.");
        }
    }

    public void excluirSilenciosamente(String caminhoRelativo) {
        if (caminhoRelativo == null || caminhoRelativo.isBlank()) {
            return;
        }
        try {
            Path alvo = resolverSeguro(caminhoRelativo);
            Files.deleteIfExists(alvo);
        } catch (Exception ex) {
            log.warn("Falha ao remover PDF temporário da nota fiscal ({}): {}", caminhoRelativo, ex.getMessage());
        }
    }

    private Path resolverSeguro(String caminhoRelativo) {
        Path normalizado = baseDir.resolve(caminhoRelativo).normalize();
        if (!normalizado.startsWith(baseDir)) {
            throw new SfarDomainException("Caminho de arquivo PDF inválido.");
        }
        return normalizado;
    }

    private void validarAssinaturaPdf(MultipartFile arquivo) {
        try (InputStream in = arquivo.getInputStream()) {
            byte[] header = in.readNBytes(PDF_MAGIC.length);
            if (header.length < PDF_MAGIC.length) {
                throw new SfarDomainException("Arquivo PDF corrompido ou inválido.");
            }
            for (int i = 0; i < PDF_MAGIC.length; i++) {
                if (header[i] != PDF_MAGIC[i]) {
                    throw new SfarDomainException("O conteúdo enviado não corresponde a um arquivo PDF válido.");
                }
            }
        } catch (IOException ex) {
            throw new SfarDomainException("Não foi possível ler o arquivo PDF enviado.");
        }
    }

    private String sanitizarNomeOriginal(String nomeOriginal) {
        if (nomeOriginal == null || nomeOriginal.isBlank()) {
            return "nota-fiscal.pdf";
        }
        Path fileNamePath = Paths.get(nomeOriginal.replace("\\", "/")).getFileName();
        String apenasNome = fileNamePath != null ? fileNamePath.toString().trim() : "nota-fiscal.pdf";
        apenasNome = apenasNome.replaceAll("[\\r\\n\"\\\\/:*?<>|]", "_");
        if (apenasNome.length() > 200) {
            apenasNome = apenasNome.substring(apenasNome.length() - 200);
        }
        return apenasNome.isBlank() ? "nota-fiscal.pdf" : apenasNome;
    }

    public record PdfArmazenado(String caminhoRelativo, String nomeOriginal) {
    }
}
