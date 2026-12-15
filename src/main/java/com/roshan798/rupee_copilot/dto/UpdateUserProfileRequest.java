package com.roshan798.rupee_copilot.dto;

import jakarta.validation.constraints.*;

import java.math.BigDecimal;
import java.time.LocalDate;

public record UpdateUserProfileRequest(

        @Size(min = 2, max = 100, message = "Full name must be between 2 and 100 characters")
        String fullName,

        @Past(message = "Date of birth must be in the past")
        LocalDate dob,

        @Pattern(regexp = "^[A-Z]{3}$", message = "Currency must be a valid 3-letter ISO code (e.g., INR, USD)")
        String preferredCurrency,

        @DecimalMin(value = "0.0", inclusive = true, message = "Monthly income cannot be negative")
        @Digits(integer = 12, fraction = 2, message = "Invalid income format")
        BigDecimal monthlyIncome,

        @Size(max = 500, message = "Financial goal summary cannot exceed 500 characters")
        String financialGoalSummary
) {
    public UpdateUserProfileRequest {
        if (fullName != null) {
            fullName = fullName.trim();
        }
        if (preferredCurrency != null) {
            preferredCurrency = preferredCurrency.trim().toUpperCase();
        }
        if (financialGoalSummary != null) {
            financialGoalSummary = financialGoalSummary.trim();
        }
    }
}