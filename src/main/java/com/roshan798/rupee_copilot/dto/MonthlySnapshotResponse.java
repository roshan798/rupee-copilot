package com.roshan798.rupee_copilot.dto;

import java.math.BigDecimal;
import java.time.Instant;

public record MonthlySnapshotResponse(
        Long id,
        Integer year,
        Integer month,
        BigDecimal totalIncome,
        BigDecimal totalSpent,
        BigDecimal savingsRate,
        String topCategory,
        String topMerchant,
        Instant createdAt
) {}