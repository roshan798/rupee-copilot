package com.roshan798.rupee_copilot.dto;

import com.roshan798.rupee_copilot.entity.CategoryType;
import com.roshan798.rupee_copilot.entity.PaymentMethod;
import com.roshan798.rupee_copilot.entity.RecurrenceFrequency;
import com.roshan798.rupee_copilot.entity.RecurringTransaction;

import java.math.BigDecimal;
import java.time.LocalDate;

public record RecurringResponse(
        Long id,
        BigDecimal amount,
        String description,
        String merchant,
        PaymentMethod paymentMethod,
        RecurrenceFrequency frequency,
        LocalDate nextRunDate,
        boolean active,
        Long categoryId,
        String categoryName,
        CategoryType categoryType
) {
    public static RecurringResponse from(RecurringTransaction r) {
        return new RecurringResponse(
                r.getId(),
                r.getAmount(),
                r.getDescription(),
                r.getMerchant(),
                r.getPaymentMethod(),
                r.getFrequency(),
                r.getNextRunDate(),
                r.isActive(),
                r.getCategory().getId(),
                r.getCategory().getName(),
                r.getCategory().getType()
        );
    }
}