package com.smartcampus.backend.security;

import org.springframework.boot.context.properties.ConfigurationProperties;

/**
 * Externalized JWT settings bound from {@code app.jwt.*}.
 */
@ConfigurationProperties(prefix = "app.jwt")
public record JwtProperties(
        String secret,
        long expirationMs
) {
}
