package com.roshan798.rupee_copilot.dto;

import com.roshan798.rupee_copilot.entity.BudgetStatus;

import java.math.BigDecimal;

public record BudgetStatusResponse(
        Long budgetId,
        Integer month,
        Integer year,
        Long categoryId,
        String categoryName, // "Overall" when categoryId is null
        BigDecimal limitAmount,
        BigDecimal spentAmount,
        BigDecimal remainingBalance,
        BigDecimal percentageUsed,
        BudgetStatus status
) {
}