package com.roshan798.rupee_copilot.rag;

public record RagSyncEvent(
        Long userId,
        EntityType entityType,
        Long entityId,
        Action action
) {
    public enum Action {UPSERT, DELETE}

    public enum EntityType {EXPENSE, BUDGET}
}