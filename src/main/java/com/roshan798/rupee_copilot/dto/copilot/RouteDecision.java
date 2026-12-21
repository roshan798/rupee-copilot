package com.roshan798.rupee_copilot.dto.copilot;

import java.util.List;

public record RouteDecision(
        List<CopilotIntent> intents,
        String reason
) {
    public RouteDecision {
        if (intents == null || intents.isEmpty()) {
            intents = List.of(CopilotIntent.GENERAL);
        } else {
            intents = intents.stream().distinct().toList();
        }
    }

    /** Convenience constructor for single-intent fallbacks. */
    public RouteDecision(CopilotIntent intent, String reason) {
        this(List.of(intent == null ? CopilotIntent.GENERAL : intent), reason);
    }

    /** Returns the primary (first) intent. */
    public CopilotIntent intent() {
        return intents.getFirst();
    }
}