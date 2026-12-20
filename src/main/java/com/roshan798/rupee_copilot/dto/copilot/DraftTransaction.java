package com.roshan798.rupee_copilot.dto.copilot;

import com.roshan798.rupee_copilot.entity.CategoryType;
import com.roshan798.rupee_copilot.entity.PaymentMethod;

import java.math.BigDecimal;
import java.time.LocalDate;

public record DraftTransaction(
        CategoryType type,           // "EXPENSE" or "INCOME"
        BigDecimal amount,
        Long categoryId,
        String categoryName,
        LocalDate date,
        String description,
        String merchant,
        PaymentMethod paymentMethod, // e.g. UPI, CASH, CARD, etc.
        String missingField    // non-null if amount/type/category is unclear
) {
}