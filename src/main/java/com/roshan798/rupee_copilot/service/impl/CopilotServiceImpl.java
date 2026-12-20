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
import com.roshan798.rupee_copilot.service.CopilotService;
import com.roshan798.rupee_copilot.service.ExpenseService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.ai.chat.messages.Message;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDate;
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

    /**
     * Main multi-agent entry point:
     * 1. Load recent memory scoped by "{userId}:{conversationId}"
     * 2. Route via Groq (GENERAL | ANALYTICS | ACTION)
     * 3. Dispatch to the matching agent
     * 4. Persist both USER and ASSISTANT turns in copilot_chat_memory
     */
    public CopilotAskResponse ask(Long userId, CopilotAskRequest request) {

        String question = request.question().trim();
        boolean isNew = request.conversationId() == null || request.conversationId().isBlank();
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
            conversationId = request.conversationId().trim();
            conversationRepo.findByIdAndUserId(UUID.fromString(conversationId), userId)
                    .ifPresent(conv -> {
                        conv.setUpdatedAt(Instant.now());
                        conversationRepo.save(conv);
                    });
        }

        String memoryKey = memoryService.toKey(userId, conversationId);

        // Fetch recent turns BEFORE appending the current question
        List<CopilotChatMessage> routerHistory = memoryService.recentMessages(memoryKey, ROUTER_HISTORY_LIMIT);
        List<Message> agentHistory = memoryService.toSpringAiMessages(
                memoryService.recentMessages(memoryKey, AGENT_HISTORY_LIMIT)
        );

        RouteDecision decision = routerAgent.classify(question, routerHistory);
        CopilotIntent intent = decision.intent();
        log.debug("Copilot route for userId={}, conv={} -> {}", userId, conversationId, intent);

        String answer;
        PendingActionDto pendingAction = null;

        switch (intent) {
            case GENERAL -> answer = generalAgent.respond(userId, question, agentHistory);
            case ANALYTICS -> answer = analyticsAgent.respond(userId, question, agentHistory);
            case ACTION -> {
                TransactionDraftAgent.DraftOutcome outcome =
                        transactionDraftAgent.draft(userId, conversationId, question, agentHistory);
                answer = outcome.answer();
                pendingAction = outcome.pendingAction();
            }
            default -> answer = generalAgent.respond(userId, question, agentHistory);
        }

        // Persist conversation turn after agent completes
        memoryService.appendMessage(memoryKey, MessageRole.USER, question);
        if (answer != null && !answer.isBlank()) {
            memoryService.appendMessage(memoryKey, MessageRole.ASSISTANT, answer);
        }

        return new CopilotAskResponse(conversationId, intent, answer, pendingAction);
    }

    /**
     * Executes a PENDING expense/income draft after explicit human confirmation.
     * Uses an atomic DB update so double-clicks cannot create duplicate ledger rows.
     */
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

        // Wire to your existing ExpenseService / IncomeService method signature here.
        // Calling your service automatically publishes RagSyncEvent -> pgvector!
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
     */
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