package com.smartcampus.backend.auth.service;

import com.smartcampus.backend.auth.dto.AuthUserDto;
import com.smartcampus.backend.auth.dto.LoginRequest;
import com.smartcampus.backend.auth.dto.LoginResponse;
import com.smartcampus.backend.auth.entity.RevokedToken;
import com.smartcampus.backend.auth.exception.RoleMismatchException;
import com.smartcampus.backend.auth.repository.RevokedTokenRepository;
import com.smartcampus.backend.security.CustomUserDetails;
import com.smartcampus.backend.security.JwtService;
import com.smartcampus.backend.user.entity.User;
import com.smartcampus.backend.user.repository.UserRepository;
import io.jsonwebtoken.Claims;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.core.userdetails.UsernameNotFoundException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.util.Date;

/**
 * Coordinates authentication, current-user lookup, and JWT revocation on logout.
 */
@Service
public class AuthService {

    private static final String BEARER_PREFIX = "Bearer ";

    private final AuthenticationManager authenticationManager;
    private final JwtService jwtService;
    private final UserRepository userRepository;
    private final RevokedTokenRepository revokedTokenRepository;

    public AuthService(
            AuthenticationManager authenticationManager,
            JwtService jwtService,
            UserRepository userRepository,
            RevokedTokenRepository revokedTokenRepository
    ) {
        this.authenticationManager = authenticationManager;
        this.jwtService = jwtService;
        this.userRepository = userRepository;
        this.revokedTokenRepository = revokedTokenRepository;
    }

    @Transactional(readOnly = true)
    public LoginResponse login(LoginRequest request) {
        String normalizedEmail = request.email().trim().toLowerCase();
        Authentication authentication = authenticationManager.authenticate(
                new UsernamePasswordAuthenticationToken(normalizedEmail, request.password())
        );

        CustomUserDetails userDetails = (CustomUserDetails) authentication.getPrincipal();
        if (request.role() != userDetails.getRoleName()) {
            throw new RoleMismatchException();
        }
        String accessToken = jwtService.generateToken(userDetails);

        AuthUserDto userDto = new AuthUserDto(
                userDetails.getId(),
                userDetails.getEmail(),
                userDetails.getFullName(),
                userDetails.getRoleName(),
                null
        );

        return new LoginResponse(
                accessToken,
                "Bearer",
                jwtService.getExpirationMs(),
                userDto
        );
    }

    @Transactional(readOnly = true)
    public AuthUserDto getCurrentUser(CustomUserDetails principal) {
        User user = userRepository.findByEmailIgnoreCase(principal.getEmail())
                .orElseThrow(() -> new UsernameNotFoundException("Authenticated user no longer exists."));

        return new AuthUserDto(
                user.getId(),
                user.getEmail(),
                user.getFullName(),
                user.getRole().getName(),
                null
        );
    }

    @Transactional
    public void logout(String authorizationHeader) {
        if (authorizationHeader != null && authorizationHeader.startsWith(BEARER_PREFIX)) {
            String token = authorizationHeader.substring(BEARER_PREFIX.length()).trim();
            if (!token.isEmpty()) {
                Claims claims = jwtService.parseClaims(token);
                String tokenId = claims.getId();
                Date expiration = claims.getExpiration();
                if (tokenId != null && !revokedTokenRepository.existsByTokenId(tokenId)) {
                    Instant expiresAt = expiration != null ? expiration.toInstant() : Instant.now();
                    revokedTokenRepository.save(RevokedToken.builder()
                            .tokenId(tokenId)
                            .expiresAt(expiresAt)
                            .build());
                }
                revokedTokenRepository.deleteByExpiresAtBefore(Instant.now());
            }
        }
        SecurityContextHolder.clearContext();
    }
}
