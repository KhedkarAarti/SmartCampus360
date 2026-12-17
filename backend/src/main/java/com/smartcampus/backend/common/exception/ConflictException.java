package com.smartcampus.backend.common.exception;

/**
 * Thrown when a business uniqueness or state conflict occurs (maps to HTTP 409).
 */
public class ConflictException extends RuntimeException {
    public ConflictException(String message) {
        super(message);
    }
}
