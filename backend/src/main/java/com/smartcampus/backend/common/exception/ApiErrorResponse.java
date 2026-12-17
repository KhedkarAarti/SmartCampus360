package com.smartcampus.backend.common.exception;

import java.time.Instant;
import java.util.Map;

/**
 * Standard JSON error payload returned across all REST endpoints.
 */
public record ApiErrorResponse(
        int status,
        String message,
        String path,
        Instant timestamp,
        Map<String, String> fieldErrors
) {
}
