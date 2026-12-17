package com.smartcampus.backend.common.exception;

/**
 * Thrown when a requested domain resource does not exist (maps to HTTP 404).
 */
public class ResourceNotFoundException extends RuntimeException {
    public ResourceNotFoundException(String message) {
        super(message);
    }
}
