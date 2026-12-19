package com.roshan798.rupee_copilot.config;

import org.springframework.ai.chat.client.ChatClient;
import org.springframework.ai.embedding.EmbeddingModel;
import org.springframework.ai.google.genai.GoogleGenAiChatModel;
import org.springframework.ai.openai.OpenAiChatModel;
import org.springframework.ai.vectorstore.VectorStore;
import org.springframework.ai.vectorstore.pgvector.PgVectorStore;
import org.springframework.ai.vectorstore.pgvector.autoconfigure.PgVectorStoreProperties;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.jdbc.core.JdbcTemplate;

@Configuration
@EnableConfigurationProperties(PgVectorStoreProperties.class)
public class AiConfig {

    @Bean
    public ChatClient groqChatClient(OpenAiChatModel groqChatModel) {
        return ChatClient.builder(groqChatModel).build();
    }

    @Bean
    public ChatClient geminiChatClient(GoogleGenAiChatModel geminiModel) {
        return ChatClient.builder(geminiModel).build();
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
