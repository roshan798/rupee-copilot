package com.roshan798.rupee_copilot.dto.copilot;

import jakarta.validation.constraints.NotBlank;

public record CopilotAskRequest(
        String conversationId, // nullable: generates a new UUID if null/blank

        @NotBlank(message = "question must not be blank")
        String question
) {}