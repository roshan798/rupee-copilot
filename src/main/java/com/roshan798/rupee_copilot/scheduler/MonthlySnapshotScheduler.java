package com.roshan798.rupee_copilot.scheduler;

import com.roshan798.rupee_copilot.dto.DashboardSummaryResponse;
import com.roshan798.rupee_copilot.entity.MonthlySnapshot;
import com.roshan798.rupee_copilot.repository.MonthlySnapshotRepo;
import com.roshan798.rupee_copilot.repository.UserRepo;
import com.roshan798.rupee_copilot.service.AnalyticsService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.YearMonth;

@Slf4j
@Component
@RequiredArgsConstructor
public class MonthlySnapshotScheduler {

    private final UserRepo userRepo;
    private final AnalyticsService analyticsService;
    private final MonthlySnapshotRepo snapshotRepo;

    // Runs at 01:00 AM on the 1st of every month
    @Scheduled(cron = "0 0 1 1 * *")
    @Transactional
    public void generatePreviousMonthSnapshots() {
        YearMonth prev = YearMonth.now().minusMonths(1);
        int created = 0;

        for (var user : userRepo.findAll()) {
            Long userId = user.getUserId();
            if (snapshotRepo.existsByUserIdAndMonthAndYear(userId, prev.getMonthValue(), prev.getYear())) {
                continue;
            }

            DashboardSummaryResponse summary = analyticsService.getDashboardSummary(
                    userId, prev.getMonthValue(), prev.getYear()
            );

            BigDecimal savingsRate = BigDecimal.ZERO;
            if (summary.totalIncome().compareTo(BigDecimal.ZERO) > 0) {
                savingsRate = summary.totalIncome()
                        .subtract(summary.totalSpent())
                        .multiply(BigDecimal.valueOf(100))
                        .divide(summary.totalIncome(), 2, RoundingMode.HALF_UP);
            }

            String topCategory = summary.categoryBreakdown().isEmpty()
                    ? null : summary.categoryBreakdown().getFirst().categoryName();
            String topMerchant = summary.topMerchants().isEmpty()
                    ? null : summary.topMerchants().getFirst().merchant();

            snapshotRepo.save(MonthlySnapshot.builder()
                    .userId(userId)
                    .month(prev.getMonthValue())
                    .year(prev.getYear())
                    .totalIncome(summary.totalIncome())
                    .totalSpent(summary.totalSpent())
                    .savingsRate(savingsRate)
                    .topCategory(topCategory)
                    .topMerchant(topMerchant)
                    .build());
            created++;
        }

        log.info("Generated {} monthly snapshots for {}/{}", created, prev.getMonthValue(), prev.getYear());
    }
}