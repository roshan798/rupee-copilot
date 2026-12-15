package com.roshan798.rupee_copilot.service;

import com.roshan798.rupee_copilot.dto.ChangePasswordRequest;
import com.roshan798.rupee_copilot.dto.UpdateUserProfileRequest;
import com.roshan798.rupee_copilot.dto.UserResponse;
import com.roshan798.rupee_copilot.entity.AccountStatus;
import com.roshan798.rupee_copilot.entity.User;
import com.roshan798.rupee_copilot.exception.ResourceNotFoundException;
import com.roshan798.rupee_copilot.repository.RefreshTokenRepo;
import com.roshan798.rupee_copilot.repository.UserRepo;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.security.authentication.BadCredentialsException;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Slf4j
@Service
@RequiredArgsConstructor
public class UserService {

    private final UserRepo userRepo;
    private final RefreshTokenRepo refreshTokenRepo;
    private final PasswordEncoder passwordEncoder;


    @Transactional(readOnly = true)
    public UserResponse getUserById(Long userId) {
        User user = findUserEntityById(userId);
        return UserResponse.from(user);
    }

    @Transactional(readOnly = true)
    public UserResponse getUserByEmail(String email) {
        String normalizedEmail = email.trim().toLowerCase();
        User user = userRepo.findByEmail(normalizedEmail)
                .orElseThrow(() -> new ResourceNotFoundException("User not found with email: " + normalizedEmail));
        return UserResponse.from(user);
    }

    @Transactional(readOnly = true)
    public Page<UserResponse> getAllUsers(Pageable pageable) {
        return userRepo.findAll(pageable).map(UserResponse::from);
    }


    @Transactional
    public UserResponse updateProfile(Long userId, UpdateUserProfileRequest request) {
        User user = findUserEntityById(userId);

        if (request.fullName() != null && !request.fullName().isBlank()) {
            user.setFullName(request.fullName());
        }
        if (request.dob() != null) {
            user.setDob(request.dob());
        }
        if (request.preferredCurrency() != null) {
            user.setPreferredCurrency(request.preferredCurrency());
        }
        if (request.monthlyIncome() != null) {
            user.setMonthlyIncome(request.monthlyIncome());
        }
        if (request.financialGoalSummary() != null) {
            user.setFinancialGoalSummary(request.financialGoalSummary());
        }

        User updatedUser = userRepo.save(user);
        log.info("Updated profile for userId={}", userId);
        return UserResponse.from(updatedUser);
    }

    @Transactional
    public void changePassword(Long userId, ChangePasswordRequest request) {
        User user = findUserEntityById(userId);

        if (!passwordEncoder.matches(request.currentPassword(), user.getPasswordHash())) {
            throw new BadCredentialsException("Current password is incorrect");
        }
        if (passwordEncoder.matches(request.newPassword(), user.getPasswordHash())) {
            throw new IllegalArgumentException("New password must be different from the current password");
        }

        user.setPasswordHash(passwordEncoder.encode(request.newPassword()));
        userRepo.save(user);

        // Revoke all existing refresh tokens so compromised sessions cannot stay logged in
        refreshTokenRepo.revokeAllByUserId(userId);
        log.info("Password changed and refresh tokens revoked for userId={}", userId);
    }

    @Transactional
    public UserResponse updateAccountStatus(Long userId, AccountStatus status) {
        User user = findUserEntityById(userId);
        user.setAccountStatus(status);

        if (status != AccountStatus.ACTIVE) {
            refreshTokenRepo.revokeAllByUserId(userId);
        }

        User saved = userRepo.save(user);
        log.info("Updated accountStatus={} for userId={}", status, userId);
        return UserResponse.from(saved);
    }

    // ==================== DELETE ====================

    /**
     * Soft-deletes the user account (preserves audit/financial history integrity)
     * and revokes all active refresh tokens.
     */
    @Transactional
    public void deactivateAccount(Long userId) {
        User user = findUserEntityById(userId);
        user.setAccountStatus(AccountStatus.DEACTIVATED); // Use SUSPENDED if DEACTIVATED isn't in your enum
        userRepo.save(user);

        refreshTokenRepo.revokeAllByUserId(userId);
        log.info("Deactivated account for userId={}", userId);
    }


    @Transactional
    public void suspendAccount(Long userId) {
        User user = findUserEntityById(userId);
        user.setAccountStatus(AccountStatus.SUSPENDED); // Use SUSPENDED if DEACTIVATED isn't in your enum
        userRepo.save(user);

        refreshTokenRepo.revokeAllByUserId(userId);
        log.info("Suspended account for userId={}", userId);
    }

    /**
     * Hard-deletes a user record (for Admin cleanup or GDPR-style permanent erasure).
     */
    @Transactional
    public void hardDeleteUser(Long userId) {
        User user = findUserEntityById(userId);
        refreshTokenRepo.deleteAllByUserId(userId);
        userRepo.delete(user);
        log.warn("Hard-deleted userId={}", userId);
    }

    // ==================== HELPERS ====================

    private User findUserEntityById(Long userId) {
        return userRepo.findById(userId)
                .orElseThrow(() -> new ResourceNotFoundException("User not found with id: " + userId));
    }
}