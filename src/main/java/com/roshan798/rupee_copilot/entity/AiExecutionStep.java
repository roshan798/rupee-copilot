package com.roshan798.rupee_copilot.entity;

import jakarta.persistence.*;
import lombok.*;

import java.time.Instant;
import java.util.UUID;

@Entity
@Table(
        name = "ai_execution_steps",
        indexes = {
                @Index(name = "idx_exec_steps_msg", columnList = "message_id, step_order"),
                @Index(name = "idx_exec_steps_created", columnList = "created_at")
        }
)
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class AiExecutionStep {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "message_id", nullable = false)
    private Long messageId;

    @Column(name = "conversation_id", nullable = false)
    private String conversationId;

    @Column(name = "user_id", nullable = false)
    private Long userId;

    @Column(name = "step_order", nullable = false)
    private int stepOrder;

    @Column(name = "step_type", nullable = false, length = 30)
    private String stepType; // ROUTER, AGENT, TOOL, RAG

    @Column(name = "label", nullable = false, length = 120)
    private String label; // e.g., "Checked Food & Dining spending"

    @Column(name = "detail", length = 255)
    private String detail; // Optional short summary

    @Column(name = "created_at", nullable = false, updatable = false)
    private Instant createdAt;

    @PrePersist
    void onCreate() {
        if (this.createdAt == null) {
            this.createdAt = Instant.now();
        }
    }
}