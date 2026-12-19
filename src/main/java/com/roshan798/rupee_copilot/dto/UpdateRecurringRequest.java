package com.roshan798.rupee_copilot.dto;

import com.roshan798.rupee_copilot.entity.PaymentMethod;
import com.roshan798.rupee_copilot.entity.RecurrenceFrequency;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Digits;
import jakarta.validation.constraints.Size;

import java.math.BigDecimal;
import java.time.LocalDate;

public record UpdateRecurringRequest(
        @DecimalMin("0.01") @Digits(integer = 10, fraction = 2)
        BigDecimal amount,
        @Size(max = 255)
        String description,
        @Size(max = 100)
        String merchant,
        PaymentMethod paymentMethod,
        RecurrenceFrequency frequency,
        LocalDate nextRunDate,
        Boolean active,
        Long categoryId
) {
}