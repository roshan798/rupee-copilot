package com.roshan798.rupee_copilot.dto.copilot;

public record RouteDecision(
        CopilotIntent intent,
        String reason
) {}