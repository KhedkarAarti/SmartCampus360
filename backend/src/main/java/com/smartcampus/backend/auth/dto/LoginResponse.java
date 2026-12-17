package com.smartcampus.backend.auth.dto;

/**
 * Login response returned upon successful authentication.
 */
public record LoginResponse(
        String accessToken,
        String tokenType,
        long expiresIn,
        AuthUserDto user
) {
}
