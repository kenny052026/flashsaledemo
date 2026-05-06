package com.core.kenny.demo.flashsaledemo.exception;

import lombok.extern.slf4j.Slf4j;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;

import java.util.Map;

/**
 * Centralized exception handling across all @RequestMapping methods.
 * Ensures the API returns a consistent JSON structure for all errors.
 */
@RestControllerAdvice
@Slf4j
public class GlobalExceptionHandler {

    /**
     * Handles known business logic errors (e.g., "Out of Stock", "Sale not started").
     * Returns a 400 Bad Request status.
     */
    @ExceptionHandler(BusinessException.class)
    public ResponseEntity<?> handleBusinessException(BusinessException e) {
        log.warn("Business logic violation: {}", e.getMessage());

        return ResponseEntity.badRequest().body(Map.of(
                "success", false,
                "message", e.getMessage(),
                "errorType", "BUSINESS_ERROR"
        ));
    }

    /**
     * Handles all unexpected system errors (e.g., DB connection failure, NullPointerException).
     * Returns a 500 Internal Server Error status.
     */
    @ExceptionHandler(Exception.class)
    public ResponseEntity<?> handleGeneralException(Exception e) {
        // Log the full stack trace for debugging, but don't expose it to the user
        log.error("Unexpected system error: ", e);

        return ResponseEntity.internalServerError().body(Map.of(
                "success", false,
                "message", "An unexpected error occurred. Please try again later.",
                "errorType", "SYSTEM_ERROR"
        ));
    }
}
