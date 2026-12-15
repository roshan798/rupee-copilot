package com.roshan798.rupee_copilot.service;

import com.roshan798.rupee_copilot.dto.AuthResult;
import com.roshan798.rupee_copilot.dto.UserResponse;

public interface AuthService {
    public AuthResult login(String email, String password);

    public AuthResult signup(String fullName, String email, String password);
}
