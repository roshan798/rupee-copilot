package com.roshan798.rupee_copilot.config;

import io.micrometer.observation.ObservationPredicate;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration
public class LangfuseObservationConfig {

    @Bean
    public ObservationPredicate aiOnlyTracingPredicate() {
        return (name, context) ->
                // Keep all Spring AI observations (chat, tool calls, embeddings, vector store, advisors)
                name.startsWith("gen_ai.")
                        || name.startsWith("spring.ai.")
                        // Optional: keep your custom copilot spans if you add @Observed later
                        || name.startsWith("copilot.");
    }
}