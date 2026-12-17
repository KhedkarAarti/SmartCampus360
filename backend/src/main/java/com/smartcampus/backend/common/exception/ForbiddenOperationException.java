package com.smartcampus.backend.common.exception;

/**
 * Thrown when an authenticated user is not permitted to act on a specific record or department (maps to HTTP 403).
 */
public class ForbiddenOperationException extends RuntimeException {
    public ForbiddenOperationException(String message) {
        super(message);
    }
}
