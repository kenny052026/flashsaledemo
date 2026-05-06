package com.core.kenny.demo.flashsaledemo.exception;

import lombok.Getter;

/**
 * Custom exception for handling domain-specific business logic failures.
 * Used to differentiate between system errors (500) and logic violations (400/422).
 */
@Getter
public class BusinessException extends RuntimeException {

    /**
     * Constructs a new BusinessException with the specified detail message.
     *
     * @param message The error message explaining the business rule violation.
     */
    public BusinessException(String message) {
        super(message);
    }
}
