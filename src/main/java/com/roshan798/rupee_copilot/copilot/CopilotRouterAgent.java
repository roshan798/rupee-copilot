package com.roshan798.rupee_copilot.copilot;

import com.roshan798.rupee_copilot.copilot.advisor.UsageTrackingAdvisor;
import com.roshan798.rupee_copilot.dto.copilot.CopilotIntent;
import com.roshan798.rupee_copilot.dto.copilot.RouteDecision;
import com.roshan798.rupee_copilot.entity.CopilotChatMessage;
import lombok.extern.slf4j.Slf4j;
import org.springframework.ai.chat.client.ChatClient;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.stereotype.Component;

import java.util.List;
import java.util.UUID;
import java.util.stream.Collectors;

@Slf4j
@Component
public class CopilotRouterAgent {

    private final ChatClient groqChatClient;

    public CopilotRouterAgent(@Qualifier("groqChatClient") ChatClient groqChatClient) {
        this.groqChatClient = groqChatClient;
    }

    public RouteDecision classify(Long userId, String conversationId, String message, List<CopilotChatMessage> recentHistory) {
        String historySnippet = recentHistory.stream()
                .map(m -> m.getRole().name() + ": " + m.getContent())
                .collect(Collectors.joining("\n"));

        // TODO: get Prompt from .st or .env
        final String systemPrompt = """
                You are the intent router for Rupee Copilot, a personal finance assistant.
                Classify the user's message into one or more intents in execution order:
                - GENERAL: greetings, concepts (e.g., 50/30/20 rule), profile questions, or general finance advice.
                - ANALYTICS: questions about the user's own spending, income, budgets, categories, or financial goals.
                - ACTION: requests to add, log, or record a new expense or income transaction.

                Rules:
                - Return a single intent for simple requests (e.g., ["ANALYTICS"]).
                - Return multiple intents only when the user clearly asks for multiple distinct tasks (e.g., ["ANALYTICS", "ACTION"]).
                - Always place ACTION last when combined with GENERAL or ANALYTICS.
                """;

        String userPrompt = historySnippet.isBlank()
                ? "Latest message: " + message
                : "Recent conversation:\n" + historySnippet + "\n\nLatest message: " + message;

        try {
            RouteDecision decision = groqChatClient.prompt()
                    .system(systemPrompt)
                    .user(userPrompt)
                    .advisors(UsageTrackingAdvisor.context(userId, conversationId, "ROUTER"))
                    .call()
                    .entity(RouteDecision.class, spec -> spec
                            .useProviderStructuredOutput()
                            .validateSchema());

            if (decision == null || decision.intent() == null) {
                return new RouteDecision(CopilotIntent.ANALYTICS, "Fallback: null router decision");
            }
            log.debug("Router decision: {} ({})", decision.intent(), decision.reason());
            return decision;
        } catch (Exception ex) {
            log.warn("Router classification failed, defaulting to ANALYTICS: {}", ex.getMessage());
            return new RouteDecision(CopilotIntent.ANALYTICS, "Fallback on error");
        }
    }
}