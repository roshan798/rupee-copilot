package com.roshan798.rupee_copilot.service.impl;

import com.roshan798.rupee_copilot.config.CacheConfig;
import com.roshan798.rupee_copilot.dto.CategorySpendSummary;
import com.roshan798.rupee_copilot.dto.DashboardSummaryResponse;
import com.roshan798.rupee_copilot.dto.MerchantSpendSummary;
import com.roshan798.rupee_copilot.entity.CategoryType;
import com.roshan798.rupee_copilot.repository.ExpenseRepo;
import com.roshan798.rupee_copilot.service.AnalyticsService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.cache.annotation.Cacheable;
import org.springframework.data.domain.PageRequest;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDate;
import java.time.YearMonth;
import java.util.List;

@Slf4j
@Service
@RequiredArgsConstructor
public class AnalyticsServiceImpl implements AnalyticsService {

    private static final int TOP_MERCHANTS_LIMIT = 5;

    private final ExpenseRepo expenseRepo;

    @Override
    @Transactional(readOnly = true)
    @Cacheable(
            value = CacheConfig.DASHBOARD_SUMMARY_CACHE,
            key = "#userId + '-' + #year + '-' + #month"
    )
    public DashboardSummaryResponse getDashboardSummary(Long userId, Integer month, Integer year) {
        log.info("Cache MISS — computing dashboard summary for userId={}, {}/{}", userId, month, year);

        YearMonth currentYm = YearMonth.of(year, month);
        LocalDate start = currentYm.atDay(1);
        LocalDate end = currentYm.atEndOfMonth();

        YearMonth prevYm = currentYm.minusMonths(1);
        LocalDate prevStart = prevYm.atDay(1);
        LocalDate prevEnd = prevYm.atEndOfMonth();

        BigDecimal totalSpent = expenseRepo.sumTotalByTypeBetweenDates(
                userId, CategoryType.EXPENSE, start, end
        );
        BigDecimal totalIncome = expenseRepo.sumTotalByTypeBetweenDates(
                userId, CategoryType.INCOME, start, end
        );
        BigDecimal prevSpent = expenseRepo.sumTotalByTypeBetweenDates(
                userId, CategoryType.EXPENSE, prevStart, prevEnd
        );

        BigDecimal changeAmount = totalSpent.subtract(prevSpent);
        BigDecimal changePercent = BigDecimal.ZERO;
        if (prevSpent.compareTo(BigDecimal.ZERO) > 0) {
            changePercent = changeAmount
                    .multiply(BigDecimal.valueOf(100))
                    .divide(prevSpent, 2, RoundingMode.HALF_UP);
        }

        List<CategorySpendSummary> breakdown = expenseRepo.sumByCategoryBetweenDates(
                userId, CategoryType.EXPENSE, start, end
        );
        List<MerchantSpendSummary> topMerchants = expenseRepo.findTopMerchantsBetweenDates(
                userId, CategoryType.EXPENSE, start, end, PageRequest.of(0, TOP_MERCHANTS_LIMIT)
        );

        return new DashboardSummaryResponse(
                month,
                year,
                totalSpent,
                totalIncome,
                prevSpent,
                changeAmount,
                changePercent,
                breakdown,
                topMerchants
        );
    }
}