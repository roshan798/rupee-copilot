package com.roshan798.rupee_copilot.config;

import com.roshan798.rupee_copilot.copilot.advisor.UsageTrackingAdvisor;
import com.roshan798.rupee_copilot.service.AiUsageService;
import org.springframework.ai.chat.client.ChatClient;
import org.springframework.ai.embedding.EmbeddingModel;
import org.springframework.ai.google.genai.GoogleGenAiChatModel;
import org.springframework.ai.openai.OpenAiChatModel;
import org.springframework.ai.vectorstore.VectorStore;
import org.springframework.ai.vectorstore.pgvector.PgVectorStore;
import org.springframework.ai.vectorstore.pgvector.autoconfigure.PgVectorStoreProperties;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.jdbc.core.JdbcTemplate;

@Configuration
@EnableConfigurationProperties(PgVectorStoreProperties.class)
public class AiConfig {

    @Bean
    public ChatClient groqChatClient(
            OpenAiChatModel groqChatModel,
            AiUsageService aiUsageService,
            @Value("${spring.ai.openai.chat.options.model}") String groqModel) {
        return ChatClient.builder(groqChatModel)
                .defaultAdvisors(spec -> spec
                        .advisors(UsageTrackingAdvisor
                                .forClient(aiUsageService, "groq", groqModel)))
                .build();
    }

    @Bean
    public ChatClient geminiChatClient(
            GoogleGenAiChatModel geminiModel,
            AiUsageService aiUsageService,
            @Value("${spring.ai.google.genai.chat.options.model}") String geminiModelName) {
        return ChatClient.builder(geminiModel)
                .defaultAdvisors(spec -> spec
                        .advisors(UsageTrackingAdvisor.forClient(aiUsageService, "google-genai", geminiModelName)))
                .build();
    }

    @Bean
    public VectorStore vectorStore(
            JdbcTemplate jdbcTemplate,
            @Qualifier("googleGenAiTextEmbedding") EmbeddingModel embeddingModel,
            PgVectorStoreProperties props) {
        return PgVectorStore.builder(jdbcTemplate, embeddingModel)
                .dimensions(props.getDimensions())
                .distanceType(props.getDistanceType())
                .indexType(props.getIndexType())
                .initializeSchema(props.isInitializeSchema())
                .build();
    }
}