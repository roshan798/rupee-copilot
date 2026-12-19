package com.roshan798.rupee_copilot.dto;

import java.math.BigDecimal;

public record CategorySpendSummary(
        Long categoryId,
        String categoryName,
        BigDecimal totalAmount
) {
}