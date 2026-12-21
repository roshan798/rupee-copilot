package com.roshan798.rupee_copilot.copilot.advisor;

import com.roshan798.rupee_copilot.entity.AiUsageLog;
import com.roshan798.rupee_copilot.service.AiUsageService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.slf4j.MDC;
import org.springframework.ai.chat.client.ChatClient;
import org.springframework.ai.chat.client.ChatClientRequest;
import org.springframework.ai.chat.client.ChatClientResponse;
import org.springframework.ai.chat.client.advisor.api.CallAdvisor;
import org.springframework.ai.chat.client.advisor.api.CallAdvisorChain;
import org.springframework.ai.chat.client.advisor.api.StreamAdvisor;
import org.springframework.ai.chat.client.advisor.api.StreamAdvisorChain;
import org.springframework.ai.chat.metadata.ChatResponseMetadata;
import org.springframework.ai.chat.metadata.Usage;
import org.springframework.ai.chat.model.ChatResponse;
import org.springframework.core.Ordered;
import reactor.core.publisher.Flux;

import java.util.Map;
import java.util.UUID;
import java.util.concurrent.atomic.AtomicReference;
import java.util.function.Consumer;

@Slf4j
@RequiredArgsConstructor
public class UsageTrackingAdvisor implements CallAdvisor, StreamAdvisor {

    public static final String CTX_USER_ID = "usage.userId";
    public static final String CTX_CONVERSATION_ID = "usage.conversationId";
    public static final String CTX_AGENT_NAME = "usage.agentName";
    public static final String CTX_PROVIDER = "usage.provider";
    public static final String CTX_MODEL_NAME = "usage.modelName";

    private final AiUsageService aiUsageService;
    private final String defaultProvider;
    private final String defaultModelName;

    /**
     * Bean-level factory: binds provider and default model once in AiConfig.
     */
    public static UsageTrackingAdvisor forClient(
            AiUsageService aiUsageService,
            String provider,
            String defaultModelName) {
        return new UsageTrackingAdvisor(aiUsageService, provider, defaultModelName);
    }

    /**
     * Call-site helper: attaches per-request user/conversation/agent metadata in one line.
     */
    public static Consumer<ChatClient.AdvisorSpec> context(
            Long userId,
            String conversationId,
            String agentName) {
        return spec -> spec
                .param(CTX_USER_ID, userId)
                .param(CTX_CONVERSATION_ID, conversationId)
                .param(CTX_AGENT_NAME, agentName);
    }

    @Override
    public String getName() {
        return "UsageTrackingAdvisor";
    }

    @Override
    public int getOrder() {
        // Runs before ToolCallingAdvisor so it wraps the whole call/tool loop once per turn
        return Ordered.HIGHEST_PRECEDENCE + 200;
    }

    @Override
    public ChatClientResponse adviseCall(ChatClientRequest request, CallAdvisorChain chain) {
        long startNanos = System.nanoTime();
        String traceId = MDC.get("traceId");

        try {
            ChatClientResponse response = chain.nextCall(request);
            long latencyMs = (System.nanoTime() - startNanos) / 1_000_000;
            ChatResponse chatResponse = response.chatResponse();
            Usage usage = extractUsage(chatResponse);
            String model = extractModel(chatResponse, request.context());

            persist(request.context(), model, usage, latencyMs, false, "SUCCESS", traceId);
            return response;
        } catch (Exception ex) {
            long latencyMs = (System.nanoTime() - startNanos) / 1_000_000;
            String model = stringFromContext(request.context(), CTX_MODEL_NAME, defaultModelName);
            persist(request.context(), model, null, latencyMs, false, "ERROR", traceId);
            throw ex;
        }
    }

    @Override
    public Flux<ChatClientResponse> adviseStream(ChatClientRequest request, StreamAdvisorChain chain) {
        long startNanos = System.nanoTime();
        String traceId = MDC.get("traceId");
        AtomicReference<Usage> lastUsage = new AtomicReference<>();
        AtomicReference<String> lastModel = new AtomicReference<>(
                stringFromContext(request.context(), CTX_MODEL_NAME, defaultModelName)
        );
        AtomicReference<String> status = new AtomicReference<>("SUCCESS");

        return chain.nextStream(request)
                .doOnNext(resp -> {
                    ChatResponse chatResponse = resp.chatResponse();
                    if (chatResponse == null) return;

                    Usage u = extractUsage(chatResponse);
                    if (u != null && u.getTotalTokens() != null && u.getTotalTokens() > 0) {
                        lastUsage.set(u);
                    }
                    String model = extractModel(chatResponse, request.context());
                    if (model != null && !"unknown".equals(model)) {
                        lastModel.set(model);
                    }
                })
                .doOnError(ex -> status.set("ERROR"))
                .doFinally(signalType -> {
                    long latencyMs = (System.nanoTime() - startNanos) / 1_000_000;
                    persist(request.context(), lastModel.get(), lastUsage.get(), latencyMs, true, status.get(), traceId);
                });
    }

    private void persist(
            Map<String, Object> ctx,
            String modelName,
            Usage usage,
            long latencyMs,
            boolean streaming,
            String status,
            String traceId
    ) {
        Long userId = longFromContext(ctx, CTX_USER_ID);
        if (userId == null) {
            log.debug("Skipping AI usage log: missing '{}' in advisor context", CTX_USER_ID);
            return;
        }

        int promptTokens = usage != null && usage.getPromptTokens() != null ? usage.getPromptTokens() : 0;
        int completionTokens = usage != null && usage.getCompletionTokens() != null ? usage.getCompletionTokens() : 0;
        int totalTokens = usage != null && usage.getTotalTokens() != null
                ? usage.getTotalTokens()
                : promptTokens + completionTokens;

        String provider = stringFromContext(ctx, CTX_PROVIDER, defaultProvider);
        String resolvedModel = (modelName != null && !"unknown".equals(modelName))
                ? modelName
                : stringFromContext(ctx, CTX_MODEL_NAME, defaultModelName);

        AiUsageLog usageLog = AiUsageLog.builder()
                .userId(userId)
                .conversationId(uuidFromContext(ctx, CTX_CONVERSATION_ID))
                .agentName(stringFromContext(ctx, CTX_AGENT_NAME, "UNKNOWN"))
                .provider(provider)
                .modelName(resolvedModel)
                .promptTokens(promptTokens)
                .completionTokens(completionTokens)
                .totalTokens(totalTokens)
                .latencyMs(latencyMs)
                .streaming(streaming)
                .status(status)
                .traceId(traceId)
                .build();

        aiUsageService.recordAsync(usageLog);
    }

    private Usage extractUsage(ChatResponse response) {
        if (response == null || response.getMetadata() == null) return null;
        return response.getMetadata().getUsage();
    }

    private String extractModel(ChatResponse response, Map<String, Object> ctx) {
        if (response != null) {
            ChatResponseMetadata meta = response.getMetadata();
            if (meta != null && meta.getModel() != null && !meta.getModel().isBlank()) {
                return meta.getModel();
            }
        }
        return stringFromContext(ctx, CTX_MODEL_NAME, defaultModelName);
    }

    private Long longFromContext(Map<String, Object> ctx, String key) {
        Object val = ctx.get(key);
        if (val instanceof Long l) return l;
        if (val instanceof Number n) return n.longValue();
        if (val instanceof String s) {
            try { return Long.parseLong(s); } catch (NumberFormatException ignored) {}
        }
        return null;
    }

    private UUID uuidFromContext(Map<String, Object> ctx, String key) {
        Object val = ctx.get(key);
        if (val instanceof UUID u) return u;
        if (val instanceof String s && !s.isBlank()) {
            try { return UUID.fromString(s); } catch (IllegalArgumentException ignored) {}
        }
        return null;
    }

    private String stringFromContext(Map<String, Object> ctx, String key, String fallback) {
        Object val = ctx.get(key);
        return val != null ? val.toString() : fallback;
    }
}