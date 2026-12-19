package com.roshan798.rupee_copilot.service.impl;

import com.roshan798.rupee_copilot.aspect.Auditable;
import com.roshan798.rupee_copilot.dto.BudgetStatusResponse;
import com.roshan798.rupee_copilot.dto.CategorySpendSummary;
import com.roshan798.rupee_copilot.dto.SetBudgetRequest;
import com.roshan798.rupee_copilot.entity.BudgetStatus;
import com.roshan798.rupee_copilot.entity.Category;
import com.roshan798.rupee_copilot.entity.CategoryType;
import com.roshan798.rupee_copilot.entity.MonthlyBudget;
import com.roshan798.rupee_copilot.entity.User;
import com.roshan798.rupee_copilot.exception.ResourceNotFoundException;
import com.roshan798.rupee_copilot.rag.RagSyncEvent;
import com.roshan798.rupee_copilot.repository.CategoryRepo;
import com.roshan798.rupee_copilot.repository.ExpenseRepo;
import com.roshan798.rupee_copilot.repository.MonthlyBudgetRepo;
import com.roshan798.rupee_copilot.repository.UserRepo;
import com.roshan798.rupee_copilot.service.BudgetService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDate;
import java.time.YearMonth;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

@Slf4j
@Service
@RequiredArgsConstructor
public class BudgetServiceImpl implements BudgetService {

    private final MonthlyBudgetRepo budgetRepo;
    private final ExpenseRepo expenseRepo;
    private final CategoryRepo categoryRepo;
    private final UserRepo userRepo;
    private final ApplicationEventPublisher eventPublisher;

    @Override
    @Transactional
    @Auditable(action = "BUDGET_UPDATED", entityType = "MonthlyBudget")
    public BudgetStatusResponse setOrUpdateBudget(Long userId, SetBudgetRequest request) {
        Category category = null;
        MonthlyBudget budget;

        if (request.categoryId() != null) {
            category = getAccessibleCategory(userId, request.categoryId());
            budget = budgetRepo.findByUser_UserIdAndCategory_IdAndMonthAndYear(
                    userId, request.categoryId(), request.month(), request.year()
            ).orElse(null);
        } else {
            budget = budgetRepo.findByUser_UserIdAndCategoryIsNullAndMonthAndYear(
                    userId, request.month(), request.year()
            ).orElse(null);
        }

        if (budget == null) {
            User userRef = userRepo.getReferenceById(userId);
            budget = MonthlyBudget.builder()
                    .user(userRef)
                    .category(category)
                    .month(request.month())
                    .year(request.year())
                    .limitAmount(request.limitAmount())
                    .build();
        } else {
            budget.setLimitAmount(request.limitAmount());
        }

        MonthlyBudget saved = budgetRepo.save(budget);
        log.info("Set budget id={} (limit={}, categoryId={}, {}/{}) for userId={}",
                saved.getId(), saved.getLimitAmount(), request.categoryId(),
                request.month(), request.year(), userId);

        eventPublisher.publishEvent(new RagSyncEvent(userId,
                RagSyncEvent.EntityType.BUDGET,
                saved.getId(),
                RagSyncEvent.Action.UPSERT)
        );

        YearMonth ym = YearMonth.of(request.year(), request.month());
        BigDecimal spent = calculateSpentForBudget(userId, saved, ym.atDay(1), ym.atEndOfMonth());
        return buildStatusResponse(saved, spent);
    }

    @Override
    @Transactional(readOnly = true)
    public List<BudgetStatusResponse> getBudgetStatus(Long userId, Integer month, Integer year) {
        YearMonth ym = YearMonth.of(year, month);
        LocalDate start = ym.atDay(1);
        LocalDate end = ym.atEndOfMonth();

        List<MonthlyBudget> budgets = budgetRepo.findAllForUserAndPeriod(userId, month, year);
        if (budgets.isEmpty()) {
            return List.of();
        }

        BigDecimal totalOverallSpent = expenseRepo.sumTotalByTypeBetweenDates(
                userId, CategoryType.EXPENSE, start, end
        );

        Map<Long, BigDecimal> spendByCategory = expenseRepo.sumByCategoryBetweenDates(
                userId, CategoryType.EXPENSE, start, end
        ).stream().collect(Collectors.toMap(
                CategorySpendSummary::categoryId,
                CategorySpendSummary::totalAmount
        ));

        return budgets.stream()
                .map(b -> {
                    BigDecimal spent = (b.getCategory() == null)
                            ? totalOverallSpent
                            : spendByCategory.getOrDefault(b.getCategory().getId(), BigDecimal.ZERO);
                    return buildStatusResponse(b, spent);
                })
                .toList();
    }

    private BigDecimal calculateSpentForBudget(Long userId, MonthlyBudget budget, LocalDate start, LocalDate end) {
        if (budget.getCategory() == null) {
            return expenseRepo.sumTotalByTypeBetweenDates(userId, CategoryType.EXPENSE, start, end);
        }
        return expenseRepo.sumByCategoryBetweenDates(userId, CategoryType.EXPENSE, start, end).stream()
                .filter(s -> s.categoryId().equals(budget.getCategory().getId()))
                .map(CategorySpendSummary::totalAmount)
                .findFirst()
                .orElse(BigDecimal.ZERO);
    }

    private BudgetStatusResponse buildStatusResponse(MonthlyBudget budget, BigDecimal spent) {
        BigDecimal limit = budget.getLimitAmount();
        BigDecimal remaining = limit.subtract(spent);
        BigDecimal percentageUsed = spent
                .multiply(BigDecimal.valueOf(100))
                .divide(limit, 2, RoundingMode.HALF_UP);

        BudgetStatus status;
        if (percentageUsed.compareTo(BigDecimal.valueOf(100)) > 0) {
            status = BudgetStatus.EXCEEDED;
        } else if (percentageUsed.compareTo(BigDecimal.valueOf(80)) > 0) {
            status = BudgetStatus.WARNING;
        } else {
            status = BudgetStatus.SAFE;
        }

        return new BudgetStatusResponse(
                budget.getId(),
                budget.getMonth(),
                budget.getYear(),
                budget.getCategory() != null ? budget.getCategory().getId() : null,
                budget.getCategory() != null ? budget.getCategory().getName() : "Overall",
                limit,
                spent,
                remaining,
                percentageUsed,
                status
        );
    }

    private Category getAccessibleCategory(Long userId, Long categoryId) {
        Category category = categoryRepo.findById(categoryId)
                .orElseThrow(() -> new ResourceNotFoundException("Category not found with id: " + categoryId));

        boolean isAccessible = category.isSystemDefault()
                || (category.getUser() != null && category.getUser().getUserId().equals(userId));
        if (!isAccessible) {
            throw new AccessDeniedException("You do not have access to use this category");
        }
        return category;
    }
}