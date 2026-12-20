package com.roshan798.rupee_copilot.copilot;

import com.roshan798.rupee_copilot.entity.CopilotChatMessage;
import com.roshan798.rupee_copilot.entity.CopilotChatMessage.MessageRole;
import com.roshan798.rupee_copilot.repository.CopilotChatMessageRepo;
import lombok.RequiredArgsConstructor;
import org.springframework.ai.chat.messages.AssistantMessage;
import org.springframework.ai.chat.messages.Message;
import org.springframework.ai.chat.messages.SystemMessage;
import org.springframework.ai.chat.messages.UserMessage;
import org.springframework.data.domain.PageRequest;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

@Service
@RequiredArgsConstructor
public class CopilotMemoryService {

    private static final int DEFAULT_WINDOW_LIMIT = 12;

    private final CopilotChatMessageRepo messageRepo;

    public String toKey(Long userId, String conversationId) {
        return CopilotChatMessage.buildConversationKey(userId, conversationId);
    }

    @Transactional
    public CopilotChatMessage appendMessage(String conversationKey, MessageRole role, String content) {
        if (conversationKey == null || conversationKey.isBlank()) {
            throw new IllegalArgumentException("conversationKey must not be null or blank");
        }
        if (role == null) {
            throw new IllegalArgumentException("role must not be null");
        }
        if (content == null || content.isBlank()) {
            throw new IllegalArgumentException("content must not be null or blank");
        }

        CopilotChatMessage message = CopilotChatMessage.builder()
                .conversationKey(conversationKey)
                .role(role)
                .content(content)
                .build();
        return messageRepo.save(message);
    }

    @Transactional(readOnly = true)
    public List<CopilotChatMessage> recentMessages(String conversationKey, int limit) {
        int effectiveLimit = limit > 0 ? limit : DEFAULT_WINDOW_LIMIT;
        List<CopilotChatMessage> newestFirst = messageRepo
                .findByConversationKeyOrderByCreatedAtDescIdDesc(
                        conversationKey, PageRequest.of(0, effectiveLimit)
                );
        List<CopilotChatMessage> chronological = new ArrayList<>(newestFirst);
        Collections.reverse(chronological);
        return chronological;
    }

    @Transactional(readOnly = true)
    public List<CopilotChatMessage> history(String conversationKey) {
        return messageRepo.findByConversationKeyOrderByCreatedAtAscIdAsc(conversationKey);
    }

    @Transactional
    public void clear(String conversationKey) {
        messageRepo.deleteByConversationKey(conversationKey);
    }

    /**
     * Converts persisted rows into Spring AI Message objects when seeding a prompt
     * or hydrating a SessionService session.
     */
    public List<Message> toSpringAiMessages(List<CopilotChatMessage> entities) {
        return entities.stream()
                .map(entity -> (Message) switch (entity.getRole()) {
                    case USER -> new UserMessage(entity.getContent());
                    case ASSISTANT -> new AssistantMessage(entity.getContent());
                    case SYSTEM -> new SystemMessage(entity.getContent());
                })
                .toList();
    }
}