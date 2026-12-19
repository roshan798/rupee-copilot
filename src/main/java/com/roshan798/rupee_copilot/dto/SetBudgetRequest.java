package com.roshan798.rupee_copilot.dto;

import jakarta.validation.constraints.*;

import java.math.BigDecimal;

public record SetBudgetRequest(

        @NotNull(message = "Month is required")
        @Min(value = 1, message = "Month must be between 1 and 12")
        @Max(value = 12, message = "Month must be between 1 and 12")
        Integer month,

        @NotNull(message = "Year is required")
        @Min(value = 2000, message = "Year must be 2000 or later")
        @Max(value = 2100, message = "Year must be 2100 or earlier")
        Integer year,

        @NotNull(message = "Limit amount is required")
        @DecimalMin(value = "0.01", message = "Limit amount must be greater than 0")
        @Digits(integer = 10, fraction = 2, message = "Limit can have at most 10 integer digits and 2 decimal places")
        BigDecimal limitAmount,

        // Optional: null means overall monthly budget
        Long categoryId
) {
}