package com.roshan798.rupee_copilot.copilot;

import com.roshan798.rupee_copilot.dto.copilot.CopilotIntent;
import com.roshan798.rupee_copilot.dto.copilot.RouteDecision;
import com.roshan798.rupee_copilot.entity.CopilotChatMessage;
import lombok.extern.slf4j.Slf4j;
import org.springframework.ai.chat.client.ChatClient;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.stereotype.Component;

import java.util.List;
import java.util.stream.Collectors;

@Slf4j
@Component
public class CopilotRouterAgent {

    private final ChatClient groqChatClient;

    public CopilotRouterAgent(@Qualifier("groqChatClient") ChatClient groqChatClient) {
        this.groqChatClient = groqChatClient;
    }

    public RouteDecision classify(String message, List<CopilotChatMessage> recentHistory) {
        String historySnippet = recentHistory.stream()
                .map(m -> m.getRole().name() + ": " + m.getContent())
                .collect(Collectors.joining("\n"));

//        TODO
        // get Prompt from .st or .env
        final String systemPrompt = """
                You are an intent router for Rupee Copilot, a personal finance assistant.
                Classify the user's LATEST message into exactly one intent:
                - GENERAL: greetings, small talk, thanks, follow-ups answerable purely from recent chat history,
                  general personal-finance concepts (e.g., 50/30/20 rule, SIPs, budgeting tips), or capability questions.
                - ANALYTICS: questions about the user's OWN past expenses, income, budgets, spending totals,
                  category comparisons, trends, or saved notes.
                - ACTION: requests to add, record, log, or create a new expense or income—including short
                  replies (like "150" or "Food") that complete a previous incomplete transaction prompt.
                """;

        String userPrompt = historySnippet.isBlank()
                ? "Latest message: " + message
                : "Recent conversation:\n" + historySnippet + "\n\nLatest message: " + message;

        try {
            RouteDecision decision = groqChatClient.prompt()
                    .system(systemPrompt)
                    .user(userPrompt)
                    .call()
                    .entity(RouteDecision.class);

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