package com.hft.ordergateway.exception;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import org.springframework.web.bind.support.WebExchangeBindException;

import java.time.Instant;
import java.util.Map;
import java.util.stream.Collectors;

/**
 * Global Exception Handler for the Order Gateway.
 * 
 * Captures validation errors and returns clean JSON responses
 * instead of default Spring error pages. Critical for load testing
 * scenarios where K6 expects consistent JSON responses.
 */
@RestControllerAdvice
public class GlobalExceptionHandler {

    private static final Logger log = LoggerFactory.getLogger(GlobalExceptionHandler.class);

    /**
     * Handles Jakarta Bean Validation errors (e.g., @NotBlank, @NotNull, @Positive).
     * Returns HTTP 400 Bad Request with a list of field-level validation errors.
     */
    @ExceptionHandler(WebExchangeBindException.class)
    public ResponseEntity<Map<String, Object>> handleValidationErrors(WebExchangeBindException ex) {
        var errors = ex.getFieldErrors().stream()
                .collect(Collectors.toMap(
                        fieldError -> fieldError.getField(),
                        fieldError -> fieldError.getDefaultMessage() != null
                                ? fieldError.getDefaultMessage()
                                : "Invalid value",
                        (existing, replacement) -> existing // Keep first error per field
                ));

        log.warn("[GATEWAY] Validation failed: {}", errors);

        return ResponseEntity.badRequest().body(Map.of(
                "status", "REJECTED",
                "message", "Order validation failed",
                "errors", errors,
                "timestamp", Instant.now().toEpochMilli()
        ));
    }

    /**
     * Catch-all handler for unexpected exceptions.
     */
    @ExceptionHandler(Exception.class)
    public ResponseEntity<Map<String, Object>> handleGenericException(Exception ex) {
        log.error("[GATEWAY] Unexpected error: {}", ex.getMessage(), ex);

        return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR).body(Map.of(
                "status", "ERROR",
                "message", "Internal server error",
                "timestamp", Instant.now().toEpochMilli()
        ));
    }
}
