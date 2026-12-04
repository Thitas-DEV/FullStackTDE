package com.unifan.FullStackTDE.service;

import com.unifan.FullStackTDE.model.RefreshToken;
import com.unifan.FullStackTDE.model.User;
import com.unifan.FullStackTDE.repository.RefreshTokenRepository;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.ResponseCookie;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.security.SecureRandom;
import java.time.Duration;
import java.time.Instant;
import java.util.Base64;
import java.util.HexFormat;
import java.util.Optional;

@Service
public class RefreshTokenService {

    public static final String REFRESH_COOKIE_NAME = "refresh_token";
    private static final int TOKEN_BYTE_LENGTH = 32;

    private final RefreshTokenRepository refreshTokenRepository;
    private final SecureRandom secureRandom = new SecureRandom();

    @Value("${api.security.refresh-token.expiration-days:30}")
    private long expirationDays;

    @Value("${api.security.cookie.secure:false}")
    private boolean cookieSecure;

    public RefreshTokenService(RefreshTokenRepository refreshTokenRepository) {
        this.refreshTokenRepository = refreshTokenRepository;
    }

    public record RotatedToken(User user, String rawRefreshToken) {
    }

    @Transactional
    public String createRefreshToken(User user) {
        String rawToken = generateOpaqueToken();
        Instant now = Instant.now();

        RefreshToken entity = RefreshToken.builder()
                .tokenHash(sha256Hex(rawToken))
                .user(user)
                .createdAt(now)
                .expiresAt(now.plus(Duration.ofDays(expirationDays)))
                .revoked(false)
                .build();

        refreshTokenRepository.save(entity);
        return rawToken;
    }

    @Transactional
    public Optional<RotatedToken> validateAndRotate(String rawToken) {
        if (rawToken == null || rawToken.isBlank()) {
            return Optional.empty();
        }

        String hash = sha256Hex(rawToken);
        Optional<RefreshToken> found = refreshTokenRepository.findByTokenHash(hash);
        if (found.isEmpty()) {
            return Optional.empty();
        }

        RefreshToken stored = found.get();
        Instant now = Instant.now();

        if (stored.isRevoked() || !stored.getExpiresAt().isAfter(now)) {
            return Optional.empty();
        }

        // Rotate: revoke current token and issue a fresh 30-day token for this session
        stored.setRevoked(true);
        refreshTokenRepository.save(stored);

        User user = stored.getUser();
        String nextRawToken = createRefreshToken(user);
        return Optional.of(new RotatedToken(user, nextRawToken));
    }

    @Transactional
    public void revoke(String rawToken) {
        if (rawToken == null || rawToken.isBlank()) {
            return;
        }
        refreshTokenRepository.findByTokenHash(sha256Hex(rawToken)).ifPresent(token -> {
            if (!token.isRevoked()) {
                token.setRevoked(true);
                refreshTokenRepository.save(token);
            }
        });
    }

    public ResponseCookie buildRefreshCookie(String rawToken) {
        return ResponseCookie.from(REFRESH_COOKIE_NAME, rawToken)
                .httpOnly(true)
                .secure(cookieSecure)
                .sameSite("Lax")
                .path("/")
                .maxAge(Duration.ofDays(expirationDays))
                .build();
    }

    public ResponseCookie buildClearCookie() {
        return ResponseCookie.from(REFRESH_COOKIE_NAME, "")
                .httpOnly(true)
                .secure(cookieSecure)
                .sameSite("Lax")
                .path("/")
                .maxAge(Duration.ZERO)
                .build();
    }

    private String generateOpaqueToken() {
        byte[] bytes = new byte[TOKEN_BYTE_LENGTH];
        secureRandom.nextBytes(bytes);
        return Base64.getUrlEncoder().withoutPadding().encodeToString(bytes);
    }

    private String sha256Hex(String value) {
        try {
            MessageDigest digest = MessageDigest.getInstance("SHA-256");
            byte[] hashed = digest.digest(value.getBytes(StandardCharsets.UTF_8));
            return HexFormat.of().formatHex(hashed);
        } catch (NoSuchAlgorithmException e) {
            throw new IllegalStateException("SHA-256 algorithm not available", e);
        }
    }
}
