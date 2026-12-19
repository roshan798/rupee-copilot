package com.roshan798.rupee_copilot.dto;

import com.roshan798.rupee_copilot.entity.CategoryType;
import com.roshan798.rupee_copilot.entity.Expense;
import com.roshan798.rupee_copilot.entity.PaymentMethod;

import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDate;

public record ExpenseResponse(
        Long id,
        BigDecimal amount,
        String description,
        String merchant,
        PaymentMethod paymentMethod,
        LocalDate transactionDate,
        Long categoryId,
        String categoryName,
        CategoryType categoryType,
        Instant createdAt,
        Instant updatedAt
) {
    public static ExpenseResponse from(Expense expense) {
        if (expense == null) {
            return null;
        }

        return new ExpenseResponse(
                expense.getId(),
                expense.getAmount(),
                expense.getDescription(),
                expense.getMerchant(),
                expense.getPaymentMethod(),
                expense.getTransactionDate(),
                expense.getCategory().getId(),
                expense.getCategory().getName(),
                expense.getCategory().getType(),
                expense.getCreatedAt(),
                expense.getUpdatedAt()
        );
    }
}