package com.roshan798.rupee_copilot.security;

import com.roshan798.rupee_copilot.entity.RefreshToken;
import com.roshan798.rupee_copilot.entity.User;
import com.roshan798.rupee_copilot.repository.RefreshTokenRepo;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.security.authentication.BadCredentialsException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.security.SecureRandom;
import java.time.Instant;
import java.util.Base64;
import java.util.HexFormat;

@Slf4j
@Service
@RequiredArgsConstructor
public class RefreshTokenService {

    // Cryptographically strong RNG; thread-safe and reused across calls
    private static final SecureRandom SECURE_RANDOM = new SecureRandom();

    private final RefreshTokenRepo refreshTokenRepo;

    @Value("${security.jwt.refresh-token-expiration-ms}")
    private long refreshTokenExpirationMs;

    @Transactional
    public String generateRefreshToken(User user) {
        String rawToken = generateOpaqueToken();
        String tokenHash = hashToken(rawToken);

        RefreshToken refreshToken = RefreshToken.builder()
                .user(user)
                .tokenHash(tokenHash) // Only store the hash so a DB leak cannot hijack sessions
                .expiresAt(Instant.now().plusMillis(refreshTokenExpirationMs))
                .revoked(false)
                .build();

        refreshTokenRepo.save(refreshToken);
        return rawToken;
    }

    // noRollbackFor ensures revokeAllUserTokens() commits even when we throw BadCredentialsException
    @Transactional(noRollbackFor = BadCredentialsException.class)
    public RotatedRefreshToken rotateRefreshToken(String rawToken) {
        if (rawToken == null || rawToken.isBlank()) {
            throw new BadCredentialsException("Refresh token is missing");
        }

        String tokenHash = hashToken(rawToken);
        RefreshToken existingToken = refreshTokenRepo.findByTokenHash(tokenHash)
                .orElseThrow(() -> new BadCredentialsException("Invalid refresh token"));

        User user = existingToken.getUser();

        // Reuse detection: an already-revoked token being replayed signals potential token theft
        if (existingToken.isRevoked()) {
            log.warn("Refresh token reuse detected for userId={}; revoking all active sessions", user.getUserId());
            revokeAllUserTokens(user);
            throw new BadCredentialsException("Refresh token reuse detected");
        }

        // Check expiration
        if (existingToken.getExpiresAt().isBefore(Instant.now())) {
            existingToken.setRevoked(true);
            refreshTokenRepo.save(existingToken);
            throw new BadCredentialsException("Refresh token has expired");
        }

        // Rotate: invalidate current token and issue a fresh replacement
        existingToken.setRevoked(true);
        refreshTokenRepo.save(existingToken);

        String newRawToken = generateRefreshToken(user);
        return new RotatedRefreshToken(user, newRawToken);
    }

    @Transactional
    public void revokeToken(String rawToken) {
        // Idempotent: if cookie is already absent, logout still succeeds cleanly
        if (rawToken == null || rawToken.isBlank()) {
            return;
        }

        String tokenHash = hashToken(rawToken);
        refreshTokenRepo.findByTokenHash(tokenHash).ifPresent(token -> {
            if (!token.isRevoked()) {
                token.setRevoked(true);
                refreshTokenRepo.save(token);
            }
        });
    }

    @Transactional
    public void revokeAllUserTokens(User user) {
        // Assumes a bulk @Modifying update query in RefreshTokenRepo for single-query efficiency
        refreshTokenRepo.revokeAllActiveTokensByUser(user);
    }

    public long getRefreshTokenExpirationSeconds() {
        return refreshTokenExpirationMs / 1000;
    }

    private String generateOpaqueToken() {
        byte[] randomBytes = new byte[32]; // 256 bits of entropy
        SECURE_RANDOM.nextBytes(randomBytes);
        return Base64.getUrlEncoder().withoutPadding().encodeToString(randomBytes);
    }

    private String hashToken(String rawToken) {
        try {
            MessageDigest digest = MessageDigest.getInstance("SHA-256");
            byte[] hashBytes = digest.digest(rawToken.getBytes(StandardCharsets.UTF_8));
            return HexFormat.of().formatHex(hashBytes); // 64-char lowercase hex string
        } catch (NoSuchAlgorithmException e) {
            throw new IllegalStateException("SHA-256 algorithm not available", e);
        }
    }

    public record RotatedRefreshToken(User user, String newRawToken) {
    }
}