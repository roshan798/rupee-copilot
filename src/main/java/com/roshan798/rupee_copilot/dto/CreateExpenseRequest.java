package com.roshan798.rupee_copilot.dto;

import com.roshan798.rupee_copilot.entity.PaymentMethod;
import jakarta.validation.constraints.*;
import lombok.Builder;

import java.math.BigDecimal;
import java.time.LocalDate;

@Builder
public record CreateExpenseRequest(

        @NotNull(message = "Amount is required")
        @DecimalMin(value = "0.01", message = "Amount must be greater than 0")
        @Digits(integer = 10, fraction = 2, message = "Amount can have at most 10 integer digits and 2 decimal places")
        BigDecimal amount,

        @Size(max = 255, message = "Description must be at most 255 characters")
        String description,

        @Size(max = 100, message = "Merchant name must be at most 100 characters")
        String merchant,

        @NotNull(message = "Payment method is required")
        PaymentMethod paymentMethod,

        @NotNull(message = "Transaction date is required")
        @PastOrPresent(message = "Transaction date cannot be in the future")
        LocalDate transactionDate,

        @NotNull(message = "Category ID is required")
        Long categoryId
) {
    public CreateExpenseRequest {
        if (description != null) {
            description = description.trim();
        }
        if (merchant != null) {
            merchant = merchant.trim();
        }
    }
}