package com.roshan798.rupee_copilot.entity;

import jakarta.persistence.*;
import lombok.*;

import java.time.Instant;
import java.util.UUID;

@Entity
@Table(
        name = "ai_usage_logs",
        indexes = {
                @Index(name = "idx_ai_usage_user_created", columnList = "user_id, created_at"),
                @Index(name = "idx_ai_usage_conv", columnList = "conversation_id")
        }
)
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class AiUsageLog {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "user_id", nullable = false)
    private Long userId;

    @Column(name = "conversation_id")
    private UUID conversationId;

    @Column(name = "agent_name", nullable = false, length = 50)
    private String agentName; // ROUTER, ANALYTICS, ACTION, GENERAL

    @Column(name = "provider", nullable = false, length = 30)
    private String provider; // groq, google-genai

    @Column(name = "model_name", nullable = false, length = 80)
    private String modelName; // openai/gpt-oss-20b, gemini-3.5-flash-lite

    @Column(name = "prompt_tokens", nullable = false)
    private int promptTokens;

    @Column(name = "completion_tokens", nullable = false)
    private int completionTokens;

    @Column(name = "total_tokens", nullable = false)
    private int totalTokens;

    @Column(name = "latency_ms")
    private long latencyMs;

    @Column(name = "streaming", nullable = false)
    private boolean streaming;

    @Column(name = "status", nullable = false, length = 20)
    private String status; // SUCCESS, ERROR

    @Column(name = "trace_id", length = 64)
    private String traceId;

    @Column(name = "created_at", nullable = false, updatable = false)
    private Instant createdAt;

    @PrePersist
    void onCreate() {
        if (this.createdAt == null) {
            this.createdAt = Instant.now();
        }
    }
}