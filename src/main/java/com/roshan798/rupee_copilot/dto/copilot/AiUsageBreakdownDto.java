package com.roshan798.rupee_copilot.dto.copilot;

public record AiUsageBreakdownDto(
        String agentName,
        String modelName,
        long promptTokens,
        long completionTokens,
        long totalTokens
) {}
