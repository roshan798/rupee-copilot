package com.roshan798.rupee_copilot.dto.copilot;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.UUID;

public record PendingActionDto(
        UUID actionId,
        String type,
        BigDecimal amount,
        Long categoryId,
        String categoryName,
        LocalDate date,
        String description,
        String merchant,
        String paymentMethod
) {
}