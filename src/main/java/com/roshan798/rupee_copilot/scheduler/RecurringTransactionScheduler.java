package com.roshan798.rupee_copilot.scheduler;

import com.roshan798.rupee_copilot.config.CacheConfig;
import com.roshan798.rupee_copilot.entity.Expense;
import com.roshan798.rupee_copilot.entity.RecurringTransaction;
import com.roshan798.rupee_copilot.repository.ExpenseRepo;
import com.roshan798.rupee_copilot.repository.RecurringTransactionRepo;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.cache.CacheManager;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.util.List;

@Slf4j
@Component
@RequiredArgsConstructor
public class RecurringTransactionScheduler {

    private final RecurringTransactionRepo recurringRepo;
    private final ExpenseRepo expenseRepo;
    private final CacheManager cacheManager;

    // Runs daily at 00:05 AM
    @Scheduled(cron = "0 5 0 * * *")
    @Transactional
    public void processDueRecurringTransactions() {
        LocalDate today = LocalDate.now();
        List<RecurringTransaction> dueList = recurringRepo.findDueTransactions(today);

        if (dueList.isEmpty()) {
            return;
        }

        int processed = 0;
        for (RecurringTransaction rt : dueList) {
            Expense expense = Expense.builder()
                    .amount(rt.getAmount())
                    .description(rt.getDescription() != null ? rt.getDescription() : "[Recurring] " + rt.getCategory().getName())
                    .merchant(rt.getMerchant())
                    .paymentMethod(rt.getPaymentMethod())
                    .transactionDate(rt.getNextRunDate())
                    .user(rt.getUser())
                    .category(rt.getCategory())
                    .build();
            expenseRepo.save(expense);

            rt.setNextRunDate(rt.getFrequency().nextDate(rt.getNextRunDate()));
            recurringRepo.save(rt);
            processed++;
        }

        var cache = cacheManager.getCache(CacheConfig.DASHBOARD_SUMMARY_CACHE);
        if (cache != null) {
            cache.clear();
        }

        log.info("Processed {} due recurring transactions for {}", processed, today);
    }
}