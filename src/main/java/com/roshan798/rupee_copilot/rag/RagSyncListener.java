package com.roshan798.rupee_copilot.rag;

import com.roshan798.rupee_copilot.repository.ExpenseRepo;
import com.roshan798.rupee_copilot.repository.MonthlyBudgetRepo;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.scheduling.annotation.Async;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.transaction.event.TransactionPhase;
import org.springframework.transaction.event.TransactionalEventListener;

@Slf4j
@Component
@RequiredArgsConstructor
public class RagSyncListener {

    private final RagDocumentService ragDocumentService;
    private final ExpenseRepo expenseRepo;
    private final MonthlyBudgetRepo budgetRepo;

    @Async
    @Transactional(propagation = Propagation.REQUIRES_NEW)
    @TransactionalEventListener(phase = TransactionPhase.AFTER_COMMIT)
    public void onRagSync(RagSyncEvent event) {
        try {
            if (event.action() == RagSyncEvent.Action.DELETE) {
                ragDocumentService.deleteDocument(event.entityType(), event.entityId());
                return;
            }

            if (event.entityType() == RagSyncEvent.EntityType.EXPENSE) {
                expenseRepo.findById(event.entityId())
                        .ifPresent(ragDocumentService::upsertExpense);
            } else if (event.entityType() == RagSyncEvent.EntityType.BUDGET) {
                budgetRepo.findById(event.entityId())
                        .ifPresent(b -> ragDocumentService.upsertBudget(
                                b,
                                b.getCategory() != null ? b.getCategory().getName() : "Uncategorized"
                        ));
            }
        } catch (Exception ex) {
            log.warn("RAG sync failed for {} {}: {}", event.entityType(), event.entityId(), ex.getMessage());
        }
    }
}