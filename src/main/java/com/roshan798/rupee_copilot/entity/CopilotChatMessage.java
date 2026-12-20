package com.roshan798.rupee_copilot.entity;

import jakarta.persistence.*;
import lombok.*;

import java.time.Instant;

@Entity
@Table(name = "copilot_chat_memory", indexes = {
        @Index(name = "idx_chat_memory_key_time", columnList = "conversation_key, created_at DESC")
})
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class CopilotChatMessage {

    public enum MessageRole {
        USER,
        ASSISTANT,
        SYSTEM
    }

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "conversation_key", nullable = false, length = 128)
    private String conversationKey; // format: "{userId}:{conversationId}"

    @Enumerated(EnumType.STRING)
    @Column(name = "role", nullable = false, length = 20)
    private MessageRole role;

    @Column(name = "content", nullable = false, columnDefinition = "TEXT")
    private String content;

    @Column(name = "created_at", nullable = false, updatable = false)
    private Instant createdAt;

    @PrePersist
    void onCreate() {
        if (this.createdAt == null) {
            this.createdAt = Instant.now();
        }
    }

    public static String buildConversationKey(Long userId, String conversationId) {
        if (userId == null || conversationId == null || conversationId.isBlank()) {
            throw new IllegalArgumentException("userId and conversationId must not be null or blank");
        }
        return userId + ":" + conversationId;
    }

    public void setConversationKey(Long userId, String conversationId) {
        this.conversationKey = buildConversationKey(userId, conversationId);
    }

}