package com.roshan798.rupee_copilot.dto.copilot;

import com.roshan798.rupee_copilot.entity.CopilotChatMessage;
import com.roshan798.rupee_copilot.entity.CopilotChatMessage.MessageRole;

import java.time.Instant;

public record CopilotMessageDto(
        Long id,
        MessageRole role,
        String content,
        Instant createdAt
) {
    public static CopilotMessageDto from(CopilotChatMessage entity) {
        return new CopilotMessageDto(
                entity.getId(),
                entity.getRole(),
                entity.getContent(),
                entity.getCreatedAt()
        );
    }
}