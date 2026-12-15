package com.roshan798.rupee_copilot.service;

import com.roshan798.rupee_copilot.dto.ChangePasswordRequest;
import com.roshan798.rupee_copilot.dto.UpdateUserProfileRequest;
import com.roshan798.rupee_copilot.dto.UserResponse;
import com.roshan798.rupee_copilot.entity.AccountStatus;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;

public interface UserService {

    UserResponse getUserById(Long userId);

    UserResponse getUserByEmail(String email);

    Page<UserResponse> getAllUsers(Pageable pageable);

    UserResponse updateProfile(Long userId, UpdateUserProfileRequest request);

    void changePassword(Long userId, ChangePasswordRequest request);

    UserResponse updateAccountStatus(Long userId, AccountStatus status);

    void deactivateAccount(Long userId);

    void suspendAccount(Long userId);

    void hardDeleteUser(Long userId);
}