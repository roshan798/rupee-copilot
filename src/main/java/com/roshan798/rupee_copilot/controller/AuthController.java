package com.roshan798.rupee_copilot.controller;

import com.roshan798.rupee_copilot.dto.*;
import com.roshan798.rupee_copilot.security.CookieUtil;
import com.roshan798.rupee_copilot.security.CustomUserDetails;
import com.roshan798.rupee_copilot.service.AuthService;
import io.swagger.v3.oas.annotations.Parameter;
import jakarta.validation.Valid;
import lombok.AllArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseCookie;
import org.springframework.http.ResponseEntity;
import org.springframework.security.web.csrf.CsrfToken;
import org.springframework.web.bind.annotation.*;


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

        ResponseCookie accessTokenCookie = cookieUtil.createAccessTokenCookie(authResult.tokens().accessToken());
        ResponseCookie refreshTokenCookie = cookieUtil.createRefreshTokenCookie(authResult.tokens().refreshToken());

        log.debug("Issued auth cookies for userId={}", authResult.user().id());

        return ResponseEntity.ok()
                .header(HttpHeaders.SET_COOKIE, accessTokenCookie.toString())
                .header(HttpHeaders.SET_COOKIE, refreshTokenCookie.toString())
                .body(ApiResponse.ok("Login successful", authResult.user()));
    }

    @ResponseStatus(HttpStatus.CREATED)
    @PostMapping("/signup")
    ResponseEntity<ApiResponse<UserResponse>> signup(@Valid @RequestBody SignupRequest req) {
        log.info("POST /api/v1/auth/signup request received for email={}", req.email());
        AuthResult authResult = authService.signup(req.fullName(), req.email(), req.password());
        ResponseCookie accessTokenCookie = cookieUtil.createAccessTokenCookie(authResult.tokens().accessToken());
        ResponseCookie refreshTokenCookie = cookieUtil.createRefreshTokenCookie(authResult.tokens().refreshToken());

        log.debug("Issued auth cookies for userId from signup={}", authResult.user().id());

        return ResponseEntity.status(HttpStatus.CREATED)
                .header(HttpHeaders.SET_COOKIE, accessTokenCookie.toString())
                .header(HttpHeaders.SET_COOKIE, refreshTokenCookie.toString())
                .body(ApiResponse.ok("Signup successful", authResult.user()));
    }

    @GetMapping("/csrf")
    public ResponseEntity<ApiResponse<Void>> getCsrfToken(@Parameter(hidden = true) CsrfToken csrfToken) {
        // Accessing csrfToken.getToken() forces Spring Security to materialize and write the XSRF-TOKEN cookie
        csrfToken.getToken();
        return ResponseEntity.ok(ApiResponse.ok("CSRF token initialized", null));
    }

    @PostMapping("/refresh")
    public ResponseEntity<ApiResponse<Void>> refresh(
            @Parameter(hidden = true) @CookieValue(name = CookieUtil.REFRESH_COOKIE_NAME, required = false) String refreshToken
    ) {
        AuthTokens tokens = authService.refreshToken(refreshToken);

        return ResponseEntity.ok()
                .header(HttpHeaders.SET_COOKIE, cookieUtil.createAccessTokenCookie(tokens.accessToken()).toString())
                .header(HttpHeaders.SET_COOKIE, cookieUtil.createRefreshTokenCookie(tokens.refreshToken()).toString())
                .body(ApiResponse.ok("Token refreshed successfully", null));
    }

    @PostMapping("/logout")
    public ResponseEntity<ApiResponse<Void>> logout(
            @Parameter(hidden = true) @CookieValue(name = CookieUtil.REFRESH_COOKIE_NAME, required = false) String refreshToken
    ) {
        log.info("POST /api/v1/auth/logout request received");

        if (refreshToken != null && !refreshToken.isBlank()) {
            authService.logout(refreshToken);
        }

        ResponseCookie clearAccessCookie = cookieUtil.clearAccessTokenCookie();
        ResponseCookie clearRefreshCookie = cookieUtil.clearRefreshTokenCookie();

        return ResponseEntity.ok()
                .header(HttpHeaders.SET_COOKIE, clearAccessCookie.toString())
                .header(HttpHeaders.SET_COOKIE, clearRefreshCookie.toString())
                .body(ApiResponse.ok("Logout successful", null));
    }

}
