package com.roshan798.rupee_copilot.dto;

public record AuthResult(
        UserResponse user,
        AuthTokens tokens
) {
}