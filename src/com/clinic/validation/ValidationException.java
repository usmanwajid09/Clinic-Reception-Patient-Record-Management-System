package com.clinic.validation;

/**
 * Thrown when domain or business rule validation fails.
 */
public class ValidationException extends RuntimeException {
    public ValidationException(String message) {
        super(message);
    }
}
