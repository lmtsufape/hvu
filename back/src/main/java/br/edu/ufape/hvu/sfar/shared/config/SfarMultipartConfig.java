package br.edu.ufape.hvu.sfar.shared.config;

import java.time.LocalDateTime;
import java.util.List;
import org.springframework.boot.web.servlet.MultipartConfigFactory;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.core.Ordered;
import org.springframework.core.annotation.Order;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.util.unit.DataSize;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import org.springframework.web.multipart.MaxUploadSizeExceededException;
import org.springframework.web.multipart.support.MissingServletRequestPartException;
import br.edu.ufape.hvu.exception.types.global.ErrorResponse;
import jakarta.servlet.MultipartConfigElement;

@Configuration
public class SfarMultipartConfig {

    @Bean
    public MultipartConfigElement sfarMultipartConfigElement() {
        MultipartConfigFactory factory = new MultipartConfigFactory();
        factory.setMaxFileSize(DataSize.ofMegabytes(10));
        factory.setMaxRequestSize(DataSize.ofMegabytes(12));
        return factory.createMultipartConfig();
    }

    @RestControllerAdvice(basePackages = "br.edu.ufape.hvu.sfar")
    @Order(Ordered.HIGHEST_PRECEDENCE)
    public static class SfarMultipartExceptionHandler {

        @ExceptionHandler(MaxUploadSizeExceededException.class)
        public ResponseEntity<ErrorResponse> handleMaxUploadSize(MaxUploadSizeExceededException ex) {
            ErrorResponse error = new ErrorResponse(
                    "Arquivo excede o limite permitido",
                    "O arquivo enviado excede o tamanho máximo permitido de 10 MB.",
                    List.of(),
                    LocalDateTime.now()
            );
            return new ResponseEntity<>(error, HttpStatus.BAD_REQUEST);
        }

        @ExceptionHandler(MissingServletRequestPartException.class)
        public ResponseEntity<ErrorResponse> handleMissingPart(MissingServletRequestPartException ex) {
            ErrorResponse error = new ErrorResponse(
                    "Parte obrigatória ausente",
                    "A parte obrigatória '" + ex.getRequestPartName() + "' não foi enviada na requisição.",
                    List.of(),
                    LocalDateTime.now()
            );
            return new ResponseEntity<>(error, HttpStatus.BAD_REQUEST);
        }
    }
}
