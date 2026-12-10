package br.edu.ufape.hvu.config;

import br.edu.ufape.hvu.exception.DuplicateAccountException;
import br.edu.ufape.hvu.exception.ResourceNotFoundException;
import br.edu.ufape.hvu.exception.InvalidJsonException;
import br.edu.ufape.hvu.exception.types.BusinessException;
import br.edu.ufape.hvu.exception.types.NotFoundException;
import br.edu.ufape.hvu.exception.types.auth.ForbiddenOperationException;
import br.edu.ufape.hvu.exception.types.auth.KeycloakAuthenticationException;
import br.edu.ufape.hvu.exception.types.global.ErrorResponse;
import jakarta.validation.ConstraintViolationException;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.http.converter.HttpMessageNotReadableException;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.annotation.ControllerAdvice;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.method.annotation.MethodArgumentTypeMismatchException;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import org.springframework.security.access.AccessDeniedException;
import java.time.LocalDateTime;
import java.util.Arrays;
import java.util.Objects;
import java.util.List;

@ControllerAdvice
public class GlobalExceptionHandler {

    private static final Logger logger = LoggerFactory.getLogger(GlobalExceptionHandler.class);

    @ExceptionHandler(KeycloakAuthenticationException.class)
    public ResponseEntity<ErrorResponse> handleKeycloakAuthenticationException(KeycloakAuthenticationException ex) {
        logger.warn("Falha de autenticação no Keycloak: {}", ex.getMessage());

        ErrorResponse errorResponse = new ErrorResponse(
                "Falha de autenticação",
                ex.getMessage(),
        stackToStringList(ex.getStackTrace()),
                LocalDateTime.now()
        );

        return new ResponseEntity<>(errorResponse, HttpStatus.UNAUTHORIZED);
    }

    @ExceptionHandler(ResourceNotFoundException.class)
    public ResponseEntity<ErrorResponse> handleNotFound(ResourceNotFoundException ex) {
        logger.warn("Recurso não encontrado: {}", ex.getMessage());
        ErrorResponse error = new ErrorResponse(
                "Recurso não encontrado",
                ex.getMessage(),
                stackToStringList(ex.getStackTrace()),
                LocalDateTime.now()
        );
        return new ResponseEntity<>(error, HttpStatus.NOT_FOUND);
    }

    @ExceptionHandler(NotFoundException.class)
    public ResponseEntity<ErrorResponse> handleNotFound(NotFoundException ex) {
        logger.warn("Recurso não encontrado : {}", ex.getMessage());

    ErrorResponse error = new ErrorResponse(
                "Recurso não encontrado",
                ex.getMessage(),
        stackToStringList(ex.getStackTrace()),
                LocalDateTime.now()
        );

        return new ResponseEntity<>(error, HttpStatus.NOT_FOUND);
    }

    @ExceptionHandler(AccessDeniedException.class)
    public ResponseEntity<ErrorResponse> handleAccessDeniedException(AccessDeniedException ex) {
        logger.warn("Acesso negado: {}", ex.getMessage());

    ErrorResponse errorResponse = new ErrorResponse(
                "Acesso negado",
                ex.getMessage(),
        stackToStringList(ex.getStackTrace()),
                LocalDateTime.now()
        );

        return new ResponseEntity<>(errorResponse, HttpStatus.FORBIDDEN);
    }

    @ExceptionHandler(ForbiddenOperationException.class)
    public ResponseEntity<ErrorResponse> handleForbidden(ForbiddenOperationException ex) {
        logger.warn("Operação proibida: {}", ex.getMessage());

    ErrorResponse errorResponse = new ErrorResponse(
                "Acesso negado",
                ex.getMessage(),
        stackToStringList(ex.getStackTrace()),
                LocalDateTime.now()
        );

        return new ResponseEntity<>(errorResponse, HttpStatus.FORBIDDEN);
    }

    @ExceptionHandler(IllegalArgumentException.class)
    public ResponseEntity<ErrorResponse> handleIllegalArgument(IllegalArgumentException ex) {
        logger.warn("Argumento inválido: {}", ex.getMessage());
    ErrorResponse error = new ErrorResponse(
                "Argumento inválido",
                ex.getMessage(),
        stackToStringList(ex.getStackTrace()),
                LocalDateTime.now()
        );
        return new ResponseEntity<>(error, HttpStatus.BAD_REQUEST);
    }

    // mensagens mais pratricas para validações @Valid no DTO
    @ExceptionHandler(MethodArgumentNotValidException.class)
    public ResponseEntity<ErrorResponse> handleValidation(MethodArgumentNotValidException ex) {
        String errorMessage = ex.getBindingResult()
                .getFieldErrors()
                .stream()
                .map(e -> e.getField() + ": " + e.getDefaultMessage())
                .findFirst()
                .orElse("Erro de validação.");

        logger.warn("Erro de validação: {}", errorMessage);

    ErrorResponse error = new ErrorResponse(
        "Erro de validação",
        errorMessage,
        stackToStringList(ex.getStackTrace()),
        LocalDateTime.now()
    );

        return new ResponseEntity<>(error, HttpStatus.BAD_REQUEST);
    }

    @ExceptionHandler(DuplicateAccountException.class)
    public ResponseEntity<ErrorResponse> handleDuplicateAccount(DuplicateAccountException ex) {
        logger.warn("Recurso duplicado: {}", ex.getMessage());

    ErrorResponse error = new ErrorResponse(
        "Conflito de dados",
        ex.getMessage(),
        stackToStringList(ex.getStackTrace()),
        LocalDateTime.now()
    );

        return new ResponseEntity<>(error, HttpStatus.CONFLICT);
    }

    @ExceptionHandler(DataIntegrityViolationException.class)
    public ResponseEntity<ErrorResponse> handleDataIntegrityViolation(DataIntegrityViolationException ex) {
        logger.error("Violação de integridade de dados: {}", Objects.requireNonNull(ex.getRootCause()).getMessage());

    ErrorResponse error = new ErrorResponse(
        "Erro de integridade de dados",
        ex.getRootCause().getMessage(), // Detalhe técnico
        stackToStringList(ex.getStackTrace()),
        LocalDateTime.now()
    );

        return new ResponseEntity<>(error, HttpStatus.BAD_REQUEST); // ou UNPROCESSABLE_ENTITY (422)
    }

    @ExceptionHandler(InvalidJsonException.class)
    public ResponseEntity<ErrorResponse> handleInvalidJson(InvalidJsonException ex) {
        logger.warn("JSON inválido: {}", ex.getMessage());

    ErrorResponse error = new ErrorResponse(
        "Erro de formatação",
        ex.getMessage(),
        stackToStringList(ex.getStackTrace()),
        LocalDateTime.now()
    );

        return new ResponseEntity<>(error, HttpStatus.BAD_REQUEST);
    }

    @ExceptionHandler(HttpMessageNotReadableException.class)
    public ResponseEntity<ErrorResponse> handleHttpMessageNotReadable(HttpMessageNotReadableException ex) {
        logger.warn("Corpo da requisição inválido ou malformado: {}", ex.getMessage());

        ErrorResponse error = new ErrorResponse(
                "Erro de formatação",
                "Corpo da requisição inválido ou malformado.",
                stackToStringList(ex.getStackTrace()),
                LocalDateTime.now()
        );

        return new ResponseEntity<>(error, HttpStatus.BAD_REQUEST);
    }

    @ExceptionHandler(MethodArgumentTypeMismatchException.class)
    public ResponseEntity<ErrorResponse> handleMethodArgumentTypeMismatch(MethodArgumentTypeMismatchException ex) {
        logger.warn("Parâmetro inválido: {}", ex.getMessage());

        ErrorResponse error = new ErrorResponse(
                "Erro de validação",
                "Um parâmetro da requisição possui formato inválido.",
                stackToStringList(ex.getStackTrace()),
                LocalDateTime.now()
        );

        return new ResponseEntity<>(error, HttpStatus.BAD_REQUEST);
    }

    @ExceptionHandler(IllegalStateException.class)
    public ResponseEntity<ErrorResponse> handleIllegalState(IllegalStateException ex) {
        logger.warn("Operação inválida: {}", ex.getMessage());

    ErrorResponse error = new ErrorResponse(
        "Operação inválida",
        ex.getMessage(),
        stackToStringList(ex.getStackTrace()),
        LocalDateTime.now()
    );

        return new ResponseEntity<>(error, HttpStatus.BAD_REQUEST);
    }

    @ExceptionHandler(BusinessException.class)
    public ResponseEntity<ErrorResponse> handleBusinessException(BusinessException ex) {
        logger.warn("Regra de negócio violada: {}", ex.getMessage());

    ErrorResponse error = new ErrorResponse(
        "Regra de negócio violada",
        ex.getMessage(),
        stackToStringList(ex.getStackTrace()),
        LocalDateTime.now()
    );

        return new ResponseEntity<>(error, HttpStatus.BAD_REQUEST);
    }

    @ExceptionHandler(ConstraintViolationException.class)
    public ResponseEntity<ErrorResponse> handleConstraintViolation(ConstraintViolationException ex) {
        String errorMessage = ex.getConstraintViolations().stream()
                .map(v -> v.getMessage())
                .findFirst()
                .orElse("Dados inválidos");

        logger.warn("Erro de validação (ConstraintViolation): {}", errorMessage);

        ErrorResponse error = new ErrorResponse(
                "Erro de validação",
                errorMessage,
                stackToStringList(ex.getStackTrace()),
                LocalDateTime.now()
        );

        return new ResponseEntity<>(error, HttpStatus.BAD_REQUEST);
    }

    @ExceptionHandler(Exception.class)
    public ResponseEntity<ErrorResponse> handleAll(Exception ex) {
        logger.error("Unhandled exception: {}", ex.getMessage(), ex);
        ErrorResponse error = new ErrorResponse(
                "Internal Server Error",
                ex.getMessage(),
                stackToStringList(ex.getStackTrace()),
                LocalDateTime.now()
        );
        return new ResponseEntity<>(error, HttpStatus.INTERNAL_SERVER_ERROR);
    }

    private List<String> stackToStringList(StackTraceElement[] stack) {
        return Arrays.stream(stack).map(StackTraceElement::toString).toList();
    }

}
