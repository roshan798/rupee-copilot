package com.roshan798.rupee_copilot.service.impl;

import com.roshan798.rupee_copilot.dto.AuthResult;
import com.roshan798.rupee_copilot.dto.AuthTokens;
import com.roshan798.rupee_copilot.dto.UserResponse;
import com.roshan798.rupee_copilot.entity.AccountStatus;
import com.roshan798.rupee_copilot.entity.RefreshToken;
import com.roshan798.rupee_copilot.entity.Role;
import com.roshan798.rupee_copilot.entity.User;
import com.roshan798.rupee_copilot.exception.DuplicateResourceException;
import com.roshan798.rupee_copilot.repository.RefreshTokenRepo;
import com.roshan798.rupee_copilot.repository.UserRepo;
import com.roshan798.rupee_copilot.security.JwtService;
import com.roshan798.rupee_copilot.security.RefreshTokenService;
import com.roshan798.rupee_copilot.service.AuthService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.authentication.BadCredentialsException;
import org.springframework.security.authentication.DisabledException;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.userdetails.UsernameNotFoundException;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.util.Objects;

@Slf4j
@Service
@RequiredArgsConstructor
public class AuthServiceImpl implements AuthService {

    private final UserRepo userRepo;
    private final AuthenticationManager authenticationManager;
    private final JwtService jwtService;
    private final RefreshTokenService refreshTokenService;
    private final PasswordEncoder passwordEncoder;
    private final RefreshTokenRepo refreshTokenRepo;

    @Override
    @Transactional
    public AuthResult login(String email, String password) {
        String normalizedEmail = email.trim().toLowerCase();
        log.debug("Attempting login for email={}", normalizedEmail);

        authenticate(normalizedEmail, password);

        User user = userRepo.findByEmail(normalizedEmail)
                .orElseThrow(() -> new UsernameNotFoundException("User not found with email: " + normalizedEmail));

        String accessToken = jwtService.generateAccessToken(user);
        String refreshToken = refreshTokenService.generateRefreshToken(user);

        user.setLastLoginAt(Instant.now());
        userRepo.save(user);

        log.info("User logged in successfully: userId={}", user.getUserId());
        return new AuthResult(UserResponse.from(user), new AuthTokens(accessToken, refreshToken));
    }

    @Override
    @Transactional
    public AuthResult signup(String fullName, String email, String password) {
        String normalizedEmail = email.trim().toLowerCase();
        String normalizedName = fullName.trim();

        log.debug("Attempting signup for email={}", normalizedEmail);

        if (userRepo.existsByEmail(normalizedEmail)) {
            throw new DuplicateResourceException("An account with this email already exists");
        }

        User user = User.builder()
                .fullName(normalizedName)
                .email(normalizedEmail)
                .passwordHash(passwordEncoder.encode(password))
                .role(Role.USER)
                .accountStatus(AccountStatus.ACTIVE)
                .build();

        User savedUser = userRepo.save(user);

        String accessToken = jwtService.generateAccessToken(savedUser);
        String refreshToken = refreshTokenService.generateRefreshToken(savedUser);

        UserResponse userInfo = UserResponse.from(savedUser);

        return new AuthResult(userInfo, new AuthTokens(accessToken, refreshToken));
    }

    private void authenticate(String email, String password) {
        Objects.requireNonNull(email, "Email must not be null");
        Objects.requireNonNull(password, "Password must not be null");

        try {
            authenticationManager.authenticate(
                    new UsernamePasswordAuthenticationToken(email, password)
            );
        } catch (DisabledException e) {
            log.warn("Login rejected: account is disabled for email={}", email);
            throw e;
        } catch (BadCredentialsException e) {
            log.warn("Login failed: invalid credentials for email={}", email);
            throw e;
        }
    }

    @Transactional
    @Override
    public AuthTokens refreshToken(String rawRefreshToken) {
        if (rawRefreshToken == null || rawRefreshToken.isBlank()) {
            throw new BadCredentialsException("Refresh token is missing");
        }

        // 1. Hash the raw cookie value (matches how RefreshTokenService saves token_hash)
        String tokenHash = refreshTokenService.hashToken(rawRefreshToken);

        RefreshToken storedToken = refreshTokenRepo.findByTokenHash(tokenHash)
                .orElseThrow(() -> new BadCredentialsException("Invalid refresh token"));

        User user = storedToken.getUser();

        // 2. Replay / reuse detection: if already revoked, invalidate all sessions for this user
        if (storedToken.isRevoked()) {
            log.warn("Refresh token reuse detected for userId={}. Revoking all active tokens.", user.getUserId());
            refreshTokenRepo.revokeAllByUserId(user.getUserId());
            throw new BadCredentialsException("Refresh token has already been used or revoked");
        }

        // 3. Check expiration
        if (storedToken.getExpiresAt().isBefore(Instant.now())) {
            storedToken.setRevoked(true);
            refreshTokenRepo.save(storedToken);
            throw new BadCredentialsException("Refresh token has expired");
        }

        // 4. Check account status (don't refresh tokens for suspended/deactivated users)
        if (user.getAccountStatus() != AccountStatus.ACTIVE) {
            refreshTokenRepo.revokeAllByUserId(user.getUserId());
            throw new BadCredentialsException("User account is not active");
        }

        // 5. Rotate: revoke old refresh token & generate new access + refresh tokens
        storedToken.setRevoked(true);
        refreshTokenRepo.save(storedToken);

        String newAccessToken = jwtService.generateAccessToken(user);
        String newRefreshToken = refreshTokenService.generateRefreshToken(user);

        return new AuthTokens(
                newAccessToken,
                newRefreshToken
        );
    }

    @Override
    @Transactional
    public void logout(String rawRefreshToken) {
        if (rawRefreshToken == null || rawRefreshToken.isBlank()) {
            return;
        }

        String tokenHash = refreshTokenService.hashToken(rawRefreshToken);

        refreshTokenRepo.findByTokenHash(tokenHash).ifPresent(token -> {
            if (!token.isRevoked()) {
                token.setRevoked(true);
                refreshTokenRepo.save(token);
                log.info("Revoked refresh token for userId={}", token.getUser().getUserId());
            }
        });
    }
}