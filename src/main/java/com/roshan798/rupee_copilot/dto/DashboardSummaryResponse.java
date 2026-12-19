package com.roshan798.rupee_copilot.dto;

import java.math.BigDecimal;
import java.util.List;

public record DashboardSummaryResponse(
        Integer month,
        Integer year,
        BigDecimal totalSpent,
        BigDecimal totalIncome,
        BigDecimal previousMonthSpent,
        BigDecimal monthOverMonthChangeAmount,
        BigDecimal monthOverMonthChangePercent,
        List<CategorySpendSummary> categoryBreakdown,
        List<MerchantSpendSummary> topMerchants
) {
}