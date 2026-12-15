package com.roshan798.rupee_copilot.dto;

import com.roshan798.rupee_copilot.entity.AccountStatus;
import com.roshan798.rupee_copilot.entity.Role;
import com.roshan798.rupee_copilot.entity.User;

import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDate;

public record UserResponse(
        Long id,
        String email,
        String fullName,
        Role role,
        LocalDate dob,
        String preferredCurrency,
        BigDecimal monthlyIncome,
        String financialGoalSummary,
        AccountStatus accountStatus,
//        Instant lastLoginAt,
        Instant createdAt
) {
    public static UserResponse from(User user) {
        if (user == null) {
            return null;
        }

        return new UserResponse(
                user.getUserId(),
                user.getEmail(),
                user.getFullName(),
                user.getRole(),
                user.getDob(),
                user.getPreferredCurrency(),
                user.getMonthlyIncome(),
                user.getFinancialGoalSummary(),
                user.getAccountStatus(),
//                user.getLastLoginAt(),
                user.getCreatedAt()
        );
    }
}