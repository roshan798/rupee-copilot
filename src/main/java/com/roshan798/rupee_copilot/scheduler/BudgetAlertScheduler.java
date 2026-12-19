package com.roshan798.rupee_copilot.scheduler;

import com.roshan798.rupee_copilot.dto.BudgetStatusResponse;
import com.roshan798.rupee_copilot.entity.BudgetStatus;
import com.roshan798.rupee_copilot.entity.Notification;
import com.roshan798.rupee_copilot.repository.NotificationRepo;
import com.roshan798.rupee_copilot.repository.UserRepo;
import com.roshan798.rupee_copilot.service.BudgetService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

import java.time.YearMonth;
import java.util.List;

@Slf4j
@Component
@RequiredArgsConstructor
public class BudgetAlertScheduler {

    private final UserRepo userRepo;
    private final BudgetService budgetService;
    private final NotificationRepo notificationRepo;

    // Runs daily at 08:00 AM
    @Scheduled(cron = "0 0 8 * * *")
    public void checkBudgetThresholds() {
        YearMonth current = YearMonth.now();
        int alertsCreated = 0;

        for (var user : userRepo.findAll()) {
            List<BudgetStatusResponse> statuses = budgetService.getBudgetStatus(
                    user.getUserId(), current.getMonthValue(), current.getYear()
            );

            for (BudgetStatusResponse b : statuses) {
                if (b.status() == BudgetStatus.WARNING || b.status() == BudgetStatus.EXCEEDED) {
                    notificationRepo.save(Notification.builder()
                            .userId(user.getUserId())
                            .type(b.status() == BudgetStatus.EXCEEDED ? "BUDGET_EXCEEDED" : "BUDGET_WARNING")
                            .title(b.categoryName() + " budget " + b.status().name())
                            .message(String.format("Used %.2f%% (₹%s of ₹%s) for %d/%d",
                                    b.percentageUsed(), b.spentAmount(), b.limitAmount(), b.month(), b.year()))
                            .build());
                    alertsCreated++;
                }
            }
        }

        log.info("Budget alert check complete: alertsCreated={}", alertsCreated);
    }
}