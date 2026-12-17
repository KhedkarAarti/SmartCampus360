package com.smartcampus.backend.auth.repository;

import com.smartcampus.backend.auth.entity.RevokedToken;
import org.springframework.data.jpa.repository.JpaRepository;

import java.time.Instant;

public interface RevokedTokenRepository extends JpaRepository<RevokedToken, Long> {

    boolean existsByTokenId(String tokenId);

    void deleteByExpiresAtBefore(Instant cutoff);
}
