package com.roshan798.rupee_copilot.dto;

import com.roshan798.rupee_copilot.entity.PaymentMethod;
import com.roshan798.rupee_copilot.entity.RecurrenceFrequency;
import jakarta.validation.constraints.*;

import java.math.BigDecimal;
import java.time.LocalDate;

public record CreateRecurringRequest(
        @NotNull @DecimalMin("0.01") @Digits(integer = 10, fraction = 2)
        BigDecimal amount,
        @Size(max = 255)
        String description,
        @Size(max = 100)
        String merchant,
        @NotNull
        PaymentMethod paymentMethod,
        @NotNull
        RecurrenceFrequency frequency,
        @NotNull
        LocalDate nextRunDate,
        @NotNull
        Long categoryId
) {
}