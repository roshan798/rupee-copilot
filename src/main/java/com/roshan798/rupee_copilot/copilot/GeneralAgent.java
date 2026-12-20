package com.roshan798.rupee_copilot.copilot;

import com.roshan798.rupee_copilot.rag.UserProfileTool;
import lombok.extern.slf4j.Slf4j;
import org.springframework.ai.chat.client.ChatClient;
import org.springframework.ai.chat.messages.Message;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.stereotype.Component;

import java.util.List;
import java.util.Map;

@Slf4j
@Component
public class GeneralAgent {

    private final ChatClient groqChatClient;
    private final UserProfileTool userProfileTool;

    public GeneralAgent(@Qualifier("groqChatClient") ChatClient groqChatClient,
                        UserProfileTool userProfileTool
    ) {
        this.groqChatClient = groqChatClient;
        this.userProfileTool = userProfileTool;
    }

    public String respond(Long userId,String question, List<Message> history) {
        log.debug("GeneralAgent handling request (history size={})", history.size());

        // TODO
        // get prompt from .st
        String systemPrompt = """
                You are Rupee Copilot, a friendly and concise personal finance assistant for Indian users (INR / ₹).
                Handle greetings, follow-ups from the conversation history, and general finance questions clearly.
                If the user asks for exact numbers from their personal ledger or wants to log a transaction,
                let them know they can ask directly and you'll check their records.
                """;

        return groqChatClient.prompt()
                .system(systemPrompt)
                .messages(history)
                .user(question)
                .tools(userProfileTool)
                .toolContext(Map.of("userId", userId))
                .call()
                .content();
    }
}