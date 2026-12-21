package com.roshan798.rupee_copilot.copilot;

import com.roshan798.rupee_copilot.copilot.advisor.UsageTrackingAdvisor;
import com.roshan798.rupee_copilot.dto.copilot.DraftTransaction;
import com.roshan798.rupee_copilot.dto.copilot.PendingActionDto;
import com.roshan798.rupee_copilot.entity.CategoryType;
import com.roshan798.rupee_copilot.entity.PaymentMethod;
import com.roshan798.rupee_copilot.entity.PendingCopilotAction;
import com.roshan798.rupee_copilot.entity.PendingCopilotAction.ActionStatus;
import com.roshan798.rupee_copilot.entity.PendingCopilotAction.ActionType;
import com.roshan798.rupee_copilot.rag.CategoryLookupTool;
import com.roshan798.rupee_copilot.repository.PendingCopilotActionRepo;
import lombok.extern.slf4j.Slf4j;
import org.springframework.ai.chat.client.ChatClient;
import org.springframework.ai.chat.messages.Message;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.Duration;
import java.time.Instant;
import java.time.LocalDate;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

/**
 * Extracts a structured EXPENSE/INCOME draft from natural language and persists it
 * as a PENDING action for Human-in-the-Loop (HITL) confirmation.
 * Never writes directly to the Expense or Income ledger tables.
 */
@Slf4j
@Component
public class TransactionDraftAgent {

    // Drafts expire after 15 minutes so stale proposals cannot be confirmed accidentally
    private static final Duration DRAFT_TTL = Duration.ofMinutes(15);

    private final ChatClient geminiChatClient;
    private final CategoryLookupTool categoryLookupTool;
    private final PendingCopilotActionRepo pendingActionRepo;

    public TransactionDraftAgent(
            @Qualifier("geminiChatClient") ChatClient geminiChatClient,
            CategoryLookupTool categoryLookupTool,
            PendingCopilotActionRepo pendingActionRepo
    ) {
        this.geminiChatClient = geminiChatClient;
        this.categoryLookupTool = categoryLookupTool;
        this.pendingActionRepo = pendingActionRepo;
    }

    /**
     * Wrapper returned to the orchestrator:
     * - answer: message shown in chat (either a clarifying question or a confirmation prompt)
     * - pendingAction: non-null only when the draft is complete and saved as PENDING
     */
    public record DraftOutcome(String answer, PendingActionDto pendingAction) {
    }

    /**
     * Calls Gemini with the user's conversation history and read-only category lookup tool,
     * validates the structured DraftTransaction, and saves a PENDING action if complete.
     */
    @Transactional
    public DraftOutcome draft(Long userId, String conversationId, String question, List<Message> history) {
        LocalDate today = LocalDate.now();

        // TODO: Move system prompt into a .st resource template (e.g. classpath:prompts/transaction-draft.st)
        String systemPrompt = """
                You extract a transaction draft (EXPENSE or INCOME) from the user's message and conversation history.
                Today's date is %s.
                - First call listCategories to get the user's real categories and match the closest categoryId & categoryName.
                - Default date to today (%s) if not specified.
                - Extract merchant if mentioned (e.g., "Domino's", "Swiggy", "Amazon"); otherwise leave it empty ("").
                - Extract paymentMethod if mentioned; if not mentioned, default to UPI.
                - If amount is missing, <= 0, or the transaction type/category is ambiguous, set missingField
                  to a short description of what is missing (e.g. "amount", "category").
                - Otherwise set missingField to "" (empty string). Never put the literal word "null" in missingField.
                """.formatted(today, today);

        // Pass userId strictly via ToolContext so the LLM cannot override or guess another tenant's ID
        DraftTransaction draft = geminiChatClient.prompt()
                .system(systemPrompt)
                .messages(history)
                .user(question)
                .advisors(UsageTrackingAdvisor.context(userId, conversationId, "ACTION"))
                .tools(categoryLookupTool)
                .toolContext(Map.of("userId", userId))
                .call()
                .entity(DraftTransaction.class, spec -> spec
                        .useProviderStructuredOutput()
                        .validateSchema());

        // Guard against null deserialization from the model
        if (draft == null) {
            return new DraftOutcome("Could you share the amount, category, and whether this is an expense or income?", null);
        }

        // Normalize missingField (Gemini may return literal "null" or "none" when schema requires a string)
        String rawMissing = draft.missingField() != null ? draft.missingField().trim() : "";
        boolean hasMissingField = !rawMissing.isEmpty()
                && !rawMissing.equalsIgnoreCase("null")
                && !rawMissing.equalsIgnoreCase("none");

        // If any required field is missing/invalid, ask the user to clarify instead of saving a draft
        if (hasMissingField
                || draft.type() == null
                || draft.amount() == null || draft.amount().compareTo(BigDecimal.ZERO) <= 0
                || draft.categoryId() == null) {
            String missing = hasMissingField ? rawMissing : "amount, type, and category";
            return new DraftOutcome("Got it! Before I prepare the draft, could you confirm the " + missing + "?", null);
        }

        ActionType actionType = draft.type() == CategoryType.INCOME
                ? ActionType.ADD_INCOME
                : ActionType.ADD_EXPENSE;

        // Apply safe defaults for optional fields
        LocalDate txDate = draft.date() != null ? draft.date() : today;
        String desc = draft.description() != null ? draft.description() : draft.categoryName();

        // Build JSONB payload stored in pending_copilot_actions
        String rawMerchant = draft.merchant() != null ? draft.merchant().trim() : "";
        String merchant = (!rawMerchant.isEmpty() && !rawMerchant.equalsIgnoreCase("null"))
                ? rawMerchant
                : null;
        PaymentMethod paymentMethod = draft.paymentMethod() != null ? draft.paymentMethod() : PaymentMethod.UPI;

        Map<String, Object> payload = new HashMap<>();
        payload.put("type", draft.type().name());
        payload.put("amount", draft.amount());
        payload.put("categoryId", draft.categoryId());
        payload.put("categoryName", draft.categoryName());
        payload.put("date", txDate.toString());
        payload.put("description", desc);
        payload.put("merchant", merchant);
        payload.put("paymentMethod", paymentMethod.name());

        // Persist as PENDING; actual Expense/Income creation happens only on /actions/{id}/confirm
        PendingCopilotAction saved = pendingActionRepo.save(PendingCopilotAction.builder()
                .userId(userId)
                .conversationId(conversationId)
                .actionType(actionType)
                .payload(payload)
                .status(ActionStatus.PENDING)
                .expiresAt(Instant.now().plus(DRAFT_TTL))
                .build());

        log.debug("Saved PENDING action {} ({}) for userId={}", saved.getId(), actionType, userId);

        // Map to frontend Confirmation Card DTO
        PendingActionDto dto = new PendingActionDto(
                saved.getId(),
                payload.get("type").toString(),
                draft.amount(),
                draft.categoryId(),
                draft.categoryName(),
                txDate,
                desc,
                merchant,
                paymentMethod.name()
        );

        String promptText = String.format(
                "Please confirm if you'd like me to log this %s of ₹%s under %s for %s.",
                dto.type().toLowerCase(), dto.amount(), dto.categoryName(), dto.date()
        );
        return new DraftOutcome(promptText, dto);
    }
}