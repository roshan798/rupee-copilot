package com.roshan798.rupee_copilot.copilot;

import com.roshan798.rupee_copilot.copilot.advisor.UsageTrackingAdvisor;
import com.roshan798.rupee_copilot.rag.UserProfileTool;
import lombok.extern.slf4j.Slf4j;
import org.springframework.ai.chat.client.ChatClient;
import org.springframework.ai.chat.client.advisor.SimpleLoggerAdvisor;
import org.springframework.ai.chat.messages.Message;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.core.io.Resource;
import org.springframework.stereotype.Component;
import reactor.core.publisher.Flux;

import java.util.List;
import java.util.Map;
import java.util.UUID;

@Slf4j
@Component
public class GeneralAgent {

    @Value("classpath:prompts/general-system.st")
    private Resource generalSystemPrompt;

    private final ChatClient groqChatClient;
    private final UserProfileTool userProfileTool;

    public GeneralAgent(@Qualifier("groqChatClient") ChatClient groqChatClient,
                        UserProfileTool userProfileTool) {
        this.groqChatClient = groqChatClient;
        this.userProfileTool = userProfileTool;
    }

    public String respond(Long userId, String conversationId, String question, List<Message> history) {
        log.debug("GeneralAgent handling request (userId={}, conversationId={}, history size={})",
                userId, conversationId, history.size());

        return groqChatClient.prompt()
                .system(generalSystemPrompt)
                .messages(history)
                .user(question)
                .advisors(new SimpleLoggerAdvisor())
                .advisors(UsageTrackingAdvisor.context(userId, conversationId, "GENERAL"))
                .tools(userProfileTool)
                .toolContext(Map.of("userId", userId))
                .call()
                .content();
    }

    public Flux<String> stream(Long userId, String conversationId, String question, List<Message> history) {
        log.debug("GeneralAgent streaming request (userId={}, conversationId={}, history size={})",
                userId, conversationId, history.size());

        return groqChatClient.prompt()
                .system(generalSystemPrompt)
                .messages(history)
                .user(question)
                .advisors(new SimpleLoggerAdvisor())
                .advisors(UsageTrackingAdvisor.context(userId, conversationId, "GENERAL"))
                .tools(userProfileTool)
                .toolContext(Map.of("userId", userId))
                .stream()
                .content();
    }
}