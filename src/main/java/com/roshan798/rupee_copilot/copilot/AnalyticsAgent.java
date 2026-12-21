package com.roshan798.rupee_copilot.copilot;

import com.roshan798.rupee_copilot.copilot.advisor.UsageTrackingAdvisor;
import com.roshan798.rupee_copilot.rag.FinanceCopilotTools;
import com.roshan798.rupee_copilot.rag.UserProfileTool;
import lombok.extern.slf4j.Slf4j;
import org.springframework.ai.chat.client.ChatClient;
import org.springframework.ai.chat.client.advisor.vectorstore.QuestionAnswerAdvisor;
import org.springframework.ai.chat.messages.Message;
import org.springframework.ai.vectorstore.SearchRequest;
import org.springframework.ai.vectorstore.VectorStore;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.core.Ordered;
import org.springframework.stereotype.Component;
import reactor.core.publisher.Flux;

import java.time.LocalDate;
import java.util.List;
import java.util.Map;
import java.util.UUID;

@Slf4j
@Component
public class AnalyticsAgent {

    private final ChatClient geminiChatClient;
    private final QuestionAnswerAdvisor qaAdvisor;
    private final FinanceCopilotTools financeCopilotTools;
    private final UserProfileTool userProfileTool;

    String systemPrompt = """
            You are Rupee Copilot's Finance Analyst (currency: INR / ₹).
            Today's date is %s.
            - Use retrieved context for notes, descriptions, and budget policies.
            - ALWAYS call the available tools (getMonthlySpendingByCategory, getRemainingBudget)
              for exact totals, category sums, or remaining budgets. Never guess numbers.
            - Keep answers concise, clear, and grounded in the returned data.
            """;

    public AnalyticsAgent(
            @Qualifier("geminiChatClient") ChatClient geminiChatClient,
            VectorStore vectorStore,
            FinanceCopilotTools financeCopilotTools,
            UserProfileTool userProfileTool
    ) {
        this.geminiChatClient = geminiChatClient;
        this.financeCopilotTools = financeCopilotTools;
        this.userProfileTool = userProfileTool;
        this.qaAdvisor = QuestionAnswerAdvisor.builder(vectorStore)
                .searchRequest(SearchRequest.builder()
                        .topK(6)
                        .similarityThreshold(0.5)
                        .build())
                .order(Ordered.HIGHEST_PRECEDENCE + 100)
                .build();
    }

    public String respond(Long userId, String conversationId, String question, List<Message> history) {
        LocalDate today = LocalDate.now();
        String filterExpression = "userId == '" + userId + "'";
        log.debug("AnalyticsAgent respond: userId={}, conversationId={}, filter={}", userId, conversationId, filterExpression);

        return geminiChatClient.prompt()
                .system(systemPrompt.formatted(today))
                .messages(history)
                .user(question)
                .advisors(qaAdvisor)
                .advisors(UsageTrackingAdvisor.context(userId, conversationId, "ANALYTICS"))
                .advisors(a -> a.param(QuestionAnswerAdvisor.FILTER_EXPRESSION, filterExpression))
                .tools(financeCopilotTools, userProfileTool)
                .toolContext(Map.of("userId", userId))
                .call()
                .content();
    }

    public Flux<String> stream(Long userId, String conversationId, String question, List<Message> history) {
        LocalDate today = LocalDate.now();
        String filterExpression = "userId == '" + userId + "'";
        log.debug("AnalyticsAgent stream: userId={}, conversationId={}, filter={}", userId, conversationId, filterExpression);

        return geminiChatClient.prompt()
                .system(systemPrompt.formatted(today))
                .messages(history)
                .user(question)
                .advisors(qaAdvisor)
                .advisors(UsageTrackingAdvisor.context(userId, conversationId, "ANALYTICS"))
                .advisors(a -> a.param(QuestionAnswerAdvisor.FILTER_EXPRESSION, filterExpression))
                .tools(financeCopilotTools, userProfileTool)
                .toolContext(Map.of("userId", userId))
                .stream()
                .content();
    }
}