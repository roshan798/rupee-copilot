package com.roshan798.rupee_copilot.dto.copilot;

import com.roshan798.rupee_copilot.entity.CopilotConversation;

import java.time.Instant;
import java.util.UUID;

public record ConversationSummaryDto(
        UUID id,
        String title,
        Instant createdAt,
        Instant updatedAt
) {
    public static ConversationSummaryDto from(CopilotConversation entity) {
        return new ConversationSummaryDto(
                entity.getId(),
                entity.getTitle(),
                entity.getCreatedAt(),
                entity.getUpdatedAt()
        );
    }
}