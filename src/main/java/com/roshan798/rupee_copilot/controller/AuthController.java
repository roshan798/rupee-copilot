package com.roshan798.rupee_copilot.controller;

import com.roshan798.rupee_copilot.dto.*;
import com.roshan798.rupee_copilot.security.CookieUtil;
import com.roshan798.rupee_copilot.service.AuthService;
import jakarta.validation.Valid;
import lombok.AllArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.HttpHeaders;
import org.springframework.http.ResponseCookie;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v1/auth")
@AllArgsConstructor
@Slf4j
public class AuthController {

    private final AuthService authService;
    private final CookieUtil cookieUtil;

    @PostMapping("/login")
    public ResponseEntity<ApiResponse<UserResponse>> login(@Valid @RequestBody LoginRequest request) {
        log.info("POST /api/v1/auth/login request received for email={}", request.getEmail());

        AuthResult authResult = authService.login(request.getEmail(), request.getPassword());

        ResponseCookie accessTokenCookie = cookieUtil.createAccessTokenCookie(authResult.accessToken());
        ResponseCookie refreshTokenCookie = cookieUtil.createRefreshTokenCookie(authResult.refreshToken());

        log.debug("Issued auth cookies for userId={}", authResult.user().id());

        return ResponseEntity.ok()
                .header(HttpHeaders.SET_COOKIE, accessTokenCookie.toString())
                .header(HttpHeaders.SET_COOKIE, refreshTokenCookie.toString())
                .body(ApiResponse.ok("Login successful", authResult.user()));
    }

    @PostMapping("/signup")
    ResponseEntity<ApiResponse<?>> signup(@Valid @RequestBody SignupRequest req) {
        log.info("POST /api/v1/auth/signup request received for email={}", req.email());
        AuthResult authResult = authService.signup(req.fullName(), req.email(), req.password());
        ResponseCookie accessTokenCookie = cookieUtil.createAccessTokenCookie(authResult.accessToken());
        ResponseCookie refreshTokenCookie = cookieUtil.createRefreshTokenCookie(authResult.refreshToken());

        log.debug("Issued auth cookies for userId={}", authResult.user().id());

        return ResponseEntity.ok()
                .header(HttpHeaders.SET_COOKIE, accessTokenCookie.toString())
                .header(HttpHeaders.SET_COOKIE, refreshTokenCookie.toString())
                .body(ApiResponse.ok("Signup successful", authResult.user()));
    }
}
