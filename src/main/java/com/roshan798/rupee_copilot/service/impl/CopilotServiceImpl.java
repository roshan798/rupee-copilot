package com.roshan798.rupee_copilot.service.impl;

import com.roshan798.rupee_copilot.copilot.*;
import com.roshan798.rupee_copilot.dto.CreateExpenseRequest;
import com.roshan798.rupee_copilot.dto.ExpenseResponse;
import com.roshan798.rupee_copilot.dto.copilot.*;
import com.roshan798.rupee_copilot.entity.CopilotChatMessage;
import com.roshan798.rupee_copilot.entity.CopilotChatMessage.MessageRole;
import com.roshan798.rupee_copilot.entity.CopilotConversation;
import com.roshan798.rupee_copilot.entity.PaymentMethod;
import com.roshan798.rupee_copilot.entity.PendingCopilotAction;
import com.roshan798.rupee_copilot.entity.PendingCopilotAction.ActionStatus;
import com.roshan798.rupee_copilot.entity.PendingCopilotAction.ActionType;
import com.roshan798.rupee_copilot.repository.CopilotConversationRepo;
import com.roshan798.rupee_copilot.repository.PendingCopilotActionRepo;
import com.roshan798.rupee_copilot.service.AiExecutionStepService;
import com.roshan798.rupee_copilot.service.AiUsageLimitService;
import com.roshan798.rupee_copilot.service.CopilotService;
import com.roshan798.rupee_copilot.service.ExpenseService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.ai.chat.messages.Message;
import org.springframework.http.HttpStatus;
import org.springframework.http.codec.ServerSentEvent;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;
import reactor.core.publisher.Flux;
import tools.jackson.databind.ObjectMapper;

import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.UUID;

@Slf4j
@Service
@RequiredArgsConstructor
public class CopilotServiceImpl implements CopilotService {

    private static final int ROUTER_HISTORY_LIMIT = 4;
    private static final int AGENT_HISTORY_LIMIT = 12;

    private final CopilotMemoryService memoryService;
    private final CopilotRouterAgent routerAgent;
    private final GeneralAgent generalAgent;
    private final AnalyticsAgent analyticsAgent;
    private final TransactionDraftAgent transactionDraftAgent;
    private final PendingCopilotActionRepo pendingActionRepo;
    private final ExpenseService expenseService;
    private final CopilotConversationRepo conversationRepo;
    private final AiExecutionStepService aiExecutionStepService;
    private final AiUsageLimitService aiUsageLimitService;
    private final ObjectMapper objectMapper;

    /**
     * Main multi-agent entry point (synchronous):
     * 1. Load recent memory scoped by "{userId}:{conversationId}"
     * 2. Route via Groq (GENERAL | ANALYTICS | ACTION)
     * 3. Dispatch to each planned agent in order while recording lightweight execution steps
     * 4. Persist USER and ASSISTANT turns + save 7-day execution steps asynchronously
     */
    @Override
    public CopilotAskResponse ask(Long userId, CopilotAskRequest request) {
        aiUsageLimitService.assertWithinQuota(userId);
        String question = request.question().trim();
        boolean isNew = request.conversationId() == null || request.conversationId().isBlank();
        String conversationId = resolveOrCreateConversation(userId, request.conversationId(), question, isNew);
        String memoryKey = memoryService.toKey(userId, conversationId);

        // Fetch recent turns BEFORE appending the current question
        List<CopilotChatMessage> routerHistory = memoryService.recentMessages(memoryKey, ROUTER_HISTORY_LIMIT);
        List<Message> agentHistory = memoryService.toSpringAiMessages(
                memoryService.recentMessages(memoryKey, AGENT_HISTORY_LIMIT)
        );

        // Collect lightweight, user-friendly execution steps for the UI (purged after 7 days)
        List<ExecutionStepDto> steps = new ArrayList<>();

        // 1. Classify intent via router agent (tracks tokens via UsageTrackingAdvisor)
        RouteDecision decision = routerAgent.classify(userId, conversationId, question, routerHistory);
        List<CopilotIntent> intents = decision.intents();
        CopilotIntent primaryIntent = intents.getFirst();
        log.debug("Copilot route for userId={}, conv={} -> {}", userId, conversationId, intents);

        steps.add(new ExecutionStepDto(
                steps.size() + 1,
                "ROUTER",
                "Routed request to " + formatIntentLabel(intents),
                decision.reason()
        ));

        StringBuilder fullAnswer = new StringBuilder();
        PendingActionDto pendingAction = null;

        // 2. Dispatch each planned intent in order
        for (CopilotIntent intent : intents) {
            steps.add(new ExecutionStepDto(
                    steps.size() + 1,
                    "AGENT",
                    statusLabelFor(intent),
                    intent.name()
            ));

            String stepAnswer;
            switch (intent) {
                case GENERAL -> stepAnswer = generalAgent.respond(userId, conversationId, question, agentHistory);
                case ANALYTICS -> stepAnswer = analyticsAgent.respond(userId, conversationId, question, agentHistory);
                case ACTION -> {
                    TransactionDraftAgent.DraftOutcome outcome =
                            transactionDraftAgent.draft(userId, conversationId, question, agentHistory);
                    stepAnswer = outcome.answer();
                    pendingAction = outcome.pendingAction();
                }
                default -> stepAnswer = generalAgent.respond(userId, conversationId, question, agentHistory);
            }

            if (stepAnswer != null && !stepAnswer.isBlank()) {
                if (!fullAnswer.isEmpty()) {
                    fullAnswer.append("\n\n");
                }
                fullAnswer.append(stepAnswer);
            }
        }

        String finalAnswer = fullAnswer.toString();

        // 3. Persist conversation turn after all agents complete
        memoryService.appendMessage(memoryKey, MessageRole.USER, question);
        if (!finalAnswer.isBlank()) {
            CopilotChatMessage savedAssistant =
                    memoryService.appendMessage(memoryKey, MessageRole.ASSISTANT, finalAnswer);
            // Save execution steps asynchronously so DB writes never block the response
            if (savedAssistant != null && savedAssistant.getId() != null) {
                aiExecutionStepService.saveStepsAsync(userId, conversationId, savedAssistant.getId(), steps);
            }
        }

        return new CopilotAskResponse(conversationId, primaryIntent, finalAnswer, pendingAction);
    }

    /**
     * Executes a PENDING expense/income draft after explicit human confirmation.
     * Uses an atomic DB update so double-clicks cannot create duplicate ledger rows.
     */
    @Override
    @Transactional
    public Map<String, Object> confirmAction(Long userId, UUID actionId) {
        PendingCopilotAction action = pendingActionRepo.findByIdAndUserId(actionId, userId)
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.NOT_FOUND, "Pending action not found"
                ));

        Instant now = Instant.now();
        if (action.getExpiresAt().isBefore(now)) {
            action.setStatus(ActionStatus.EXPIRED);
            pendingActionRepo.save(action);
            throw new ResponseStatusException(
                    HttpStatus.GONE, "This draft has expired. Please ask Copilot to prepare a new one."
            );
        }

        // Atomic PENDING -> CONFIRMED transition prevents duplicate writes
        int updated = pendingActionRepo.transitionFromPending(
                actionId, userId, ActionStatus.CONFIRMED, now
        );
        if (updated == 0) {
            throw new ResponseStatusException(
                    HttpStatus.CONFLICT, "This action has already been processed."
            );
        }

        Map<String, Object> payload = action.getPayload();
        BigDecimal amount = new BigDecimal(payload.get("amount").toString());
        Long categoryId = Long.parseLong(payload.get("categoryId").toString());
        LocalDate date = LocalDate.parse(payload.get("date").toString());
        String description = payload.getOrDefault("description", "").toString();
        String merchant = payload.get("merchant") != null ? payload.get("merchant").toString() : null;
        PaymentMethod paymentMethod = payload.get("paymentMethod") != null
                ? PaymentMethod.valueOf(payload.get("paymentMethod").toString())
                : PaymentMethod.UPI;

        // Calling ExpenseService automatically publishes RagSyncEvent -> pgvector
        Object savedRecord = executeLedgerCreate(
                userId, action.getActionType(), amount, categoryId, date, description, merchant, paymentMethod
        );
        String memoryKey = memoryService.toKey(userId, action.getConversationId());
        memoryService.appendMessage(
                memoryKey,
                MessageRole.ASSISTANT,
                String.format("Confirmed and saved %s of ₹%s (%s) on %s.",
                        action.getActionType() == ActionType.ADD_INCOME ? "income" : "expense",
                        amount, description, date)
        );

        return Map.of(
                "actionId", actionId,
                "status", ActionStatus.CONFIRMED.name(),
                "message", "Transaction saved successfully.",
                "record", savedRecord
        );
    }

    /**
     * Cancels a PENDING draft so it can never be executed later.
     */
    @Override
    @Transactional
    public Map<String, Object> cancelAction(Long userId, UUID actionId) {
        PendingCopilotAction action = pendingActionRepo.findByIdAndUserId(actionId, userId)
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.NOT_FOUND, "Pending action not found"
                ));

        int updated = pendingActionRepo.transitionFromPending(
                actionId, userId, ActionStatus.CANCELLED, Instant.now()
        );
        if (updated == 0) {
            throw new ResponseStatusException(
                    HttpStatus.CONFLICT, "This action is no longer pending."
            );
        }

        return Map.of(
                "actionId", actionId,
                "status", ActionStatus.CANCELLED.name(),
                "message", "Draft cancelled."
        );
    }

    /**
     * Returns full persisted chat history for the authenticated user's conversation.
     * Note: You can batch-attach 7-day execution steps in the DTO using
     * aiExecutionStepService.getStepsByMessageIds(...) once CopilotMessageDto includes `steps`.
     */
    @Override
    @Transactional(readOnly = true)
    public List<CopilotMessageDto> getConversationMessages(Long userId, String conversationId) {
        String memoryKey = memoryService.toKey(userId, conversationId);
        return memoryService.history(memoryKey).stream()
                .map(CopilotMessageDto::from)
                .toList();
    }

    @Override
    @Transactional(readOnly = true)
    public List<ConversationSummaryDto> getConversations(Long userId) {
        return conversationRepo.findByUserIdOrderByUpdatedAtDesc(userId).stream()
                .map(ConversationSummaryDto::from)
                .toList();
    }

    @Override
    @Transactional
    public void deleteConversation(Long userId, String conversationId) {
        UUID convId = UUID.fromString(conversationId.trim());
        CopilotConversation conv = conversationRepo.findByIdAndUserId(convId, userId)
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.NOT_FOUND, "Conversation not found"
                ));
        String memoryKey = memoryService.toKey(userId, convId.toString());
        memoryService.clear(memoryKey);
        conversationRepo.delete(conv);
    }

    /**
     * Multi-intent SSE streaming entry point.
     * Emits: meta -> (token | status | action)* -> done | error
     * Also records lightweight execution steps and saves them asynchronously after the stream finishes.
     */
    @Override
    public Flux<ServerSentEvent<String>> askStream(Long userId, CopilotAskRequest request) {
        aiUsageLimitService.assertWithinQuota(userId);
        String question = request.question().trim();
        boolean isNew = request.conversationId() == null || request.conversationId().isBlank();
        String conversationId = resolveOrCreateConversation(userId, request.conversationId(), question, isNew);

        String memoryKey = memoryService.toKey(userId, conversationId);
        List<CopilotChatMessage> routerHistory = memoryService.recentMessages(memoryKey, ROUTER_HISTORY_LIMIT);
        List<Message> agentHistory = memoryService.toSpringAiMessages(
                memoryService.recentMessages(memoryKey, AGENT_HISTORY_LIMIT)
        );

        List<ExecutionStepDto> steps = new ArrayList<>();

        // 1. Route synchronously (returns ordered list of intents)
        RouteDecision decision = routerAgent.classify(userId, conversationId, question, routerHistory);
        List<CopilotIntent> intents = decision.intents();
        CopilotIntent primaryIntent = intents.getFirst();
        log.debug("Copilot stream route for userId={}, conv={} -> {}", userId, conversationId, intents);

        steps.add(new ExecutionStepDto(
                steps.size() + 1,
                "ROUTER",
                "Routed request to " + formatIntentLabel(intents),
                decision.reason()
        ));

        ServerSentEvent<String> metaEvent = sseEvent("meta", Map.of(
                "conversationId", conversationId,
                "intent", primaryIntent.name(),
                "intents", intents.stream().map(Enum::name).toList()
        ));

        StringBuilder fullAnswer = new StringBuilder();
        List<Flux<ServerSentEvent<String>>> stepFluxes = new ArrayList<>();
        stepFluxes.add(Flux.just(metaEvent));

        for (int i = 0; i < intents.size(); i++) {
            CopilotIntent intent = intents.get(i);
            boolean isTransition = i > 0;

            steps.add(new ExecutionStepDto(
                    steps.size() + 1,
                    "AGENT",
                    statusLabelFor(intent),
                    intent.name()
            ));

            // Emit live status event for multi-intent transitions
            if (isTransition) {
                stepFluxes.add(Flux.just(sseEvent("status", Map.of(
                        "step", intent.name(),
                        "label", statusLabelFor(intent)
                ))));
            }

            if (intent == CopilotIntent.ACTION) {
                // Keep ACTION synchronous for schema validation + DB save
                Flux<ServerSentEvent<String>> actionFlux = Flux.defer(() -> {
                    CopilotAskResponse actionResp = draftActionOnly(userId, conversationId, question, agentHistory);
                    if (actionResp.answer() != null && !actionResp.answer().isBlank()) {
                        if (!fullAnswer.isEmpty()) {
                            fullAnswer.append("\n\n");
                        }
                        fullAnswer.append(actionResp.answer());
                    }
                    return Flux.just(sseEvent("action", actionResp));
                });
                stepFluxes.add(actionFlux);
            } else {
                // Stream GENERAL or ANALYTICS token-by-token
                Flux<String> tokenFlux = (intent == CopilotIntent.GENERAL)
                        ? generalAgent.stream(userId, conversationId, question, agentHistory)
                        : analyticsAgent.stream(userId, conversationId, question, agentHistory);

                Flux<ServerSentEvent<String>> textStep = Flux.defer(() -> {
                    if (!fullAnswer.isEmpty()) {
                        fullAnswer.append("\n\n");
                    }
                    return tokenFlux
                            .doOnNext(fullAnswer::append)
                            .map(chunk -> sseEvent("token", Map.of("text", chunk)));
                });
                stepFluxes.add(textStep);
            }
        }

        // Persist once all steps finish, save execution steps asynchronously, then emit done
        Flux<ServerSentEvent<String>> finalizeFlux = Flux.defer(() -> {
            memoryService.appendMessage(memoryKey, MessageRole.USER, question);
            if (!fullAnswer.isEmpty()) {
                CopilotChatMessage savedAssistant =
                        memoryService.appendMessage(memoryKey, MessageRole.ASSISTANT, fullAnswer.toString());
                if (savedAssistant != null && savedAssistant.getId() != null) {
                    aiExecutionStepService.saveStepsAsync(userId, conversationId, savedAssistant.getId(), steps);
                }
            }
            return Flux.just(sseEvent("done", Map.of(
                    "conversationId", conversationId,
                    "intent", primaryIntent.name(),
                    "intents", intents.stream().map(Enum::name).toList()
            )));
        });

        stepFluxes.add(finalizeFlux);

        return Flux.concat(stepFluxes)
                .onErrorResume(ex -> {
                    log.error("Streaming error for conversationId={}", conversationId, ex);
                    return Flux.just(sseEvent("error", Map.of("message", "Failed to generate response")));
                });
    }

    private String statusLabelFor(CopilotIntent intent) {
        return switch (intent) {
            case ACTION -> "Now preparing your transaction draft...";
            case ANALYTICS -> "Now analyzing your financial data...";
            case GENERAL -> "Now putting together the explanation...";
        };
    }

    private String formatIntentLabel(List<CopilotIntent> intents) {
        return String.join(" -> ", intents.stream().map(Enum::name).toList());
    }

    /**
     * Drafts an action WITHOUT appending to memory yet (askStream persists the combined reply at the end).
     */
    private CopilotAskResponse draftActionOnly(
            Long userId,
            String conversationId,
            String question,
            List<Message> agentHistory
    ) {
        TransactionDraftAgent.DraftOutcome outcome =
                transactionDraftAgent.draft(userId, conversationId, question, agentHistory);
        return new CopilotAskResponse(conversationId, CopilotIntent.ACTION, outcome.answer(), outcome.pendingAction());
    }

    private ServerSentEvent<String> sseEvent(String eventName, Object data) {
        try {
            return ServerSentEvent.<String>builder()
                    .event(eventName)
                    .data(objectMapper.writeValueAsString(data))
                    .build();
        } catch (Exception e) {
            throw new IllegalStateException("Failed to serialize SSE payload for event=" + eventName, e);
        }
    }

    private String resolveOrCreateConversation(Long userId, String reqConversationId, String question, boolean isNew) {
        String conversationId;
        if (isNew) {
            UUID newId = UUID.randomUUID();
            String title = question.length() > 50 ? question.substring(0, 47) + "..." : question;
            conversationRepo.save(CopilotConversation.builder()
                    .id(newId)
                    .userId(userId)
                    .title(title)
                    .build());
            conversationId = newId.toString();
        } else {
            conversationId = reqConversationId.trim();
            conversationRepo.findByIdAndUserId(UUID.fromString(conversationId), userId)
                    .ifPresent(conv -> {
                        conv.setUpdatedAt(Instant.now());
                        conversationRepo.save(conv);
                    });
        }
        return conversationId;
    }

    private ExpenseResponse executeLedgerCreate(
            Long userId,
            ActionType actionType,
            BigDecimal amount,
            Long categoryId,
            LocalDate date,
            String description,
            String merchant,
            PaymentMethod paymentMethod
    ) {
        CreateExpenseRequest request = CreateExpenseRequest.builder()
                .amount(amount)
                .categoryId(categoryId)
                .description(description)
                .merchant(merchant)
                .paymentMethod(paymentMethod)
                .transactionDate(date)
                .build();

        log.debug("Executing ledger write {} for userId={}, amount={}, categoryId={}, date={}, paymentMethod={}",
                actionType, userId, amount, categoryId, date, paymentMethod);

        // Works for both ADD_EXPENSE and ADD_INCOME (category type determines expense vs income)
        return expenseService.createExpense(userId, request);
    }
}