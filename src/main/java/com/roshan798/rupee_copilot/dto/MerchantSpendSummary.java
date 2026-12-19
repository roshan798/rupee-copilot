package com.roshan798.rupee_copilot.dto;

import java.math.BigDecimal;

public record MerchantSpendSummary(
        String merchant,
        BigDecimal totalAmount,
        Long transactionCount
) {
}