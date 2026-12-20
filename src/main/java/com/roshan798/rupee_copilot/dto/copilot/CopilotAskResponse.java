package com.roshan798.rupee_copilot.dto.copilot;

public record CopilotAskResponse(
        String conversationId,
        CopilotIntent intent,
        String answer,
        PendingActionDto pendingAction
) {}