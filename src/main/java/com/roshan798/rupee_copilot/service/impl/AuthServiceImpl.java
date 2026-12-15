package com.roshan798.rupee_copilot.service.impl;

import com.roshan798.rupee_copilot.dto.AuthResult;
import com.roshan798.rupee_copilot.dto.UserResponse;
import com.roshan798.rupee_copilot.entity.AccountStatus;
import com.roshan798.rupee_copilot.entity.Role;
import com.roshan798.rupee_copilot.entity.User;
import com.roshan798.rupee_copilot.exception.DuplicateResourceException;
import com.roshan798.rupee_copilot.repository.UserRepo;
import com.roshan798.rupee_copilot.security.CookieUtil;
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

        log.info("User logged in successfully: userId={}", user.getUserId());
        return new AuthResult(UserResponse.from(user), accessToken, refreshToken);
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

        return new AuthResult(userInfo, accessToken, refreshToken);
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
}