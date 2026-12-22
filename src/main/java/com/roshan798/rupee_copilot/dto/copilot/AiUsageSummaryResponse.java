package com.roshan798.rupee_copilot.dto.copilot;

import java.time.Instant;
import java.util.List;

public record AiUsageSummaryResponse(
        int days,
        Instant since,
        long totalTokens,
        List<AiUsageBreakdownDto> breakdown
) {}
