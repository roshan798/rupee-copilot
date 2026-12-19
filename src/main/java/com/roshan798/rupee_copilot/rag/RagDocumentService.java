package com.roshan798.rupee_copilot.rag;

import com.roshan798.rupee_copilot.entity.Expense;
import com.roshan798.rupee_copilot.entity.MonthlyBudget;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.jspecify.annotations.NonNull;
import org.springframework.ai.document.Document;
import org.springframework.ai.vectorstore.VectorStore;
import org.springframework.stereotype.Service;

import java.nio.charset.StandardCharsets;
import java.util.List;
import java.util.Map;
import java.util.UUID;

@Slf4j
@Service
@RequiredArgsConstructor
public class RagDocumentService {

    private final VectorStore vectorStore;

    public void upsertExpense(Expense expense) {
        String docId = toUuid("expense-" + expense.getId());
        String content = getContent(expense);

        Document doc = new Document(
                docId,
                content,
                Map.of(
                        "userId", String.valueOf(expense.getUser().getUserId()),
                        "type", RagSyncEvent.EntityType.EXPENSE.name(),
                        "entityId", String.valueOf(expense.getId())
                )
        );

        vectorStore.delete(List.of(docId));
        vectorStore.add(List.of(doc));
        log.debug("Upserted Expense RAG vector {} (expense-{})", docId, expense.getId());
    }

    public void upsertBudget(MonthlyBudget budget, String categoryName) {
        String docId = toUuid("budget-" + budget.getId());
        String content = String.format(
                "Monthly budget policy for %s in %d-%02d: limit ₹%s.",
                categoryName,
                budget.getYear(),
                budget.getMonth(),
                budget.getLimitAmount()
        );

        Document doc = new Document(
                docId,
                content,
                Map.of(
                        "userId", String.valueOf(budget.getUser().getUserId()),
                        "type", RagSyncEvent.EntityType.BUDGET.name(),
                        "entityId", String.valueOf(budget.getId())
                )
        );

        vectorStore.delete(List.of(docId));
        vectorStore.add(List.of(doc));
        log.debug("Upserted Budget RAG vector {} (budget-{})", docId, budget.getId());
    }

    public void deleteDocument(RagSyncEvent.EntityType entityType, Long entityId) {
        String docId = toUuid(entityType.name().toLowerCase() + "-" + entityId);
        vectorStore.delete(List.of(docId));
        log.debug("Deleted RAG vector {} ({}-{})", docId, entityType.name().toLowerCase(), entityId);
    }

    private static String toUuid(String key) {
        return UUID.nameUUIDFromBytes(key.getBytes(StandardCharsets.UTF_8)).toString();
    }

    private static @NonNull String getContent(Expense expense) {
        String categoryName = expense.getCategory() != null
                ? expense.getCategory().getName()
                : "Uncategorized";

        return String.format(
                "Expense on %s: ₹%s spent at %s for category %s via %s. Notes: %s",
                expense.getCreatedAt(),
                expense.getAmount(),
                expense.getMerchant(),
                categoryName,
                expense.getPaymentMethod(),
                expense.getDescription() != null ? expense.getDescription() : "None"
        );
    }
}