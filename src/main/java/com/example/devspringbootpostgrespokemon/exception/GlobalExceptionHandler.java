package com.example.devspringbootpostgrespokemon.exception;

import lombok.extern.slf4j.Slf4j;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.http.converter.HttpMessageNotReadableException;
import org.springframework.security.core.AuthenticationException;
import org.springframework.validation.FieldError;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;

import javax.persistence.EntityNotFoundException;
import javax.validation.ConstraintViolationException;
import java.util.Map;
import java.util.Objects;
import java.util.stream.Collectors;

@Slf4j
@RestControllerAdvice
public class GlobalExceptionHandler {

    /**
     * Mensaje genérico: no revela si falló el usuario o la contraseña.
     */
    private static final String INVALID_CREDENTIALS = "Invalid username or password";

    @ExceptionHandler(AuthenticationException.class)
    public ResponseEntity<ErrorResponse> handleAuthentication(AuthenticationException ex) {
        log.debug("Authentication failed: {}", ex.getMessage());

        return toResponse(ErrorResponse.of(
                HttpStatus.UNAUTHORIZED,
                INVALID_CREDENTIALS));
    }

    @ExceptionHandler(MethodArgumentNotValidException.class)
    public ResponseEntity<ErrorResponse> handleValidation(MethodArgumentNotValidException ex) {
        Map<String, String> fieldErrors = ex.getBindingResult().getFieldErrors().stream()
                .collect(Collectors.toMap(
                        FieldError::getField,
                        error -> Objects.requireNonNullElse(
                                error.getDefaultMessage(),
                                "invalid value"),
                        (first, second) -> first));

        return toResponse(ErrorResponse.withFieldErrors(
                HttpStatus.BAD_REQUEST,
                "Validation failed",
                fieldErrors));
    }

    @ExceptionHandler(ConstraintViolationException.class)
    public ResponseEntity<ErrorResponse> handleConstraintViolation(ConstraintViolationException ex) {
        return toResponse(ErrorResponse.of(
                HttpStatus.BAD_REQUEST,
                ex.getMessage()));
    }

    @ExceptionHandler(HttpMessageNotReadableException.class)
    public ResponseEntity<ErrorResponse> handleUnreadableBody(HttpMessageNotReadableException ex) {
        return toResponse(ErrorResponse.of(
                HttpStatus.BAD_REQUEST,
                "Malformed request body"));
    }

    @ExceptionHandler({
            DuplicatePokemonException.class,
            MovementConflictException.class,
            EvolutionConflictException.class,
            StatisticsConflictException.class
    })
    public ResponseEntity<ErrorResponse> handleConflict(RuntimeException ex) {
        return toResponse(ErrorResponse.of(
                HttpStatus.CONFLICT,
                ex.getMessage()));
    }

    @ExceptionHandler(EntityNotFoundException.class)
    public ResponseEntity<String> handleNotFound(EntityNotFoundException ex) {
        return ResponseEntity
                .status(HttpStatus.NOT_FOUND)
                .body(ex.getMessage());
    }

    private static ResponseEntity<ErrorResponse> toResponse(ErrorResponse body) {
        return ResponseEntity.status(body.getStatus()).body(body);
    }
}
