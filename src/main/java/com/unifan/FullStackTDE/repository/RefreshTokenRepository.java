package com.unifan.FullStackTDE.repository;

import com.unifan.FullStackTDE.model.RefreshToken;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.time.Instant;
import java.util.Optional;

@Repository
public interface RefreshTokenRepository extends JpaRepository<RefreshToken, Long> {
    Optional<RefreshToken> findByTokenHash(String tokenHash);

    void deleteByExpiresAtBefore(Instant now);

    void deleteByUserId(Integer userId);
}
