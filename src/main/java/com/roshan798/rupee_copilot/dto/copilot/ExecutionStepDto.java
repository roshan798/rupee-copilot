package com.roshan798.rupee_copilot.dto.copilot;

public record ExecutionStepDto(
        int stepOrder,
        String stepType,
        String label,
        String detail
) {}