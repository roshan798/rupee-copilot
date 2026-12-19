package com.roshan798.rupee_copilot.service.impl;

import com.roshan798.rupee_copilot.aspect.Auditable;
import com.roshan798.rupee_copilot.config.CacheConfig;
import com.roshan798.rupee_copilot.dto.CategorySpendSummary;
import com.roshan798.rupee_copilot.dto.CreateExpenseRequest;
import com.roshan798.rupee_copilot.dto.ExpenseResponse;
import com.roshan798.rupee_copilot.dto.UpdateExpenseRequest;
import com.roshan798.rupee_copilot.entity.Category;
import com.roshan798.rupee_copilot.entity.CategoryType;
import com.roshan798.rupee_copilot.entity.Expense;
import com.roshan798.rupee_copilot.entity.User;
import com.roshan798.rupee_copilot.exception.ResourceNotFoundException;
import com.roshan798.rupee_copilot.rag.RagSyncEvent;
import com.roshan798.rupee_copilot.repository.CategoryRepo;
import com.roshan798.rupee_copilot.repository.ExpenseRepo;
import com.roshan798.rupee_copilot.repository.UserRepo;
import com.roshan798.rupee_copilot.service.ExpenseService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.cache.annotation.CacheEvict;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.YearMonth;
import java.util.List;

@Slf4j
@Service
@RequiredArgsConstructor
public class ExpenseServiceImpl implements ExpenseService {

    private final CategoryRepo categoryRepo;
    private final UserRepo userRepo;
    private final ExpenseRepo expenseRepo;
    private final ApplicationEventPublisher eventPublisher;

    @Override
    @Transactional
    @CacheEvict(value = CacheConfig.DASHBOARD_SUMMARY_CACHE, allEntries = true)
    @Auditable(action = "EXPENSE_CREATED", entityType = "Expense")
    public ExpenseResponse createExpense(Long userId, CreateExpenseRequest request) {
        Category category = getAccessibleCategory(userId, request.categoryId());
        User userRef = userRepo.getReferenceById(userId);

        Expense expense = Expense.builder()
                .amount(request.amount())
                .description(request.description())
                .merchant(request.merchant())
                .paymentMethod(request.paymentMethod())
                .transactionDate(request.transactionDate())
                .user(userRef)
                .category(category)
                .build();

        Expense savedExpense = expenseRepo.save(expense);

        eventPublisher.publishEvent(new RagSyncEvent(userId,
                RagSyncEvent.EntityType.EXPENSE,
                savedExpense.getId(),
                RagSyncEvent.Action.UPSERT)
        );

        log.info("Created expense id={} (amount={}, categoryId={}) for userId={}",
                savedExpense.getId(), savedExpense.getAmount(), category.getId(), userId);

        return ExpenseResponse.from(savedExpense);
    }

    @Override
    @Transactional(readOnly = true)
    public ExpenseResponse getExpenseById(Long userId, Long expenseId) {
        Expense expense = findOwnedExpense(userId, expenseId);
        return ExpenseResponse.from(expense);
    }

    @Override
    @Transactional(readOnly = true)
    public Page<ExpenseResponse> getExpenses(
            Long userId,
            Integer month,
            Integer year,
            Long categoryId,
            Pageable pageable
    ) {
        LocalDate startDate = null;
        LocalDate endDate = null;

        if (month != null && year != null) {
            YearMonth ym = YearMonth.of(year, month);
            startDate = ym.atDay(1);
            endDate = ym.atEndOfMonth();
        } else if (year != null) {
            startDate = LocalDate.of(year, 1, 1);
            endDate = LocalDate.of(year, 12, 31);
        }

        return expenseRepo.findExpensesWithFilters(userId, startDate, endDate, categoryId, pageable)
                .map(ExpenseResponse::from);
    }

    @Override
    @Transactional
    @CacheEvict(value = CacheConfig.DASHBOARD_SUMMARY_CACHE, allEntries = true)
    @Auditable(action = "EXPENSE_UPDATED", entityType = "Expense")
    public ExpenseResponse updateExpense(Long userId, Long expenseId, UpdateExpenseRequest request) {
        Expense expense = findOwnedExpense(userId, expenseId);

        if (request.amount() != null) {
            expense.setAmount(request.amount());
        }
        if (request.description() != null) {
            expense.setDescription(request.description());
        }
        if (request.merchant() != null) {
            expense.setMerchant(request.merchant());
        }
        if (request.paymentMethod() != null) {
            expense.setPaymentMethod(request.paymentMethod());
        }
        if (request.transactionDate() != null) {
            expense.setTransactionDate(request.transactionDate());
        }
        if (request.categoryId() != null && !request.categoryId().equals(expense.getCategory().getId())) {
            Category newCategory = getAccessibleCategory(userId, request.categoryId());
            expense.setCategory(newCategory);
        }

        Expense updated = expenseRepo.save(expense);
        eventPublisher.publishEvent(new RagSyncEvent(userId,
                RagSyncEvent.EntityType.EXPENSE,
                updated.getId(),
                RagSyncEvent.Action.UPSERT)
        );
        log.info("Updated expense id={} for userId={}", updated.getId(), userId);

        return ExpenseResponse.from(updated);
    }

    @Override
    @Transactional
    @CacheEvict(value = CacheConfig.DASHBOARD_SUMMARY_CACHE, allEntries = true)
    @Auditable(action = "EXPENSE_DELETED", entityType = "Expense")
    public void deleteExpense(Long userId, Long expenseId) {
        Expense expense = findOwnedExpense(userId, expenseId);
        expenseRepo.delete(expense);

        eventPublisher.publishEvent(new RagSyncEvent(userId,
                RagSyncEvent.EntityType.EXPENSE,
                expenseId,
                RagSyncEvent.Action.DELETE)
        );
        log.info("Deleted expense id={} for userId={}", expenseId, userId);
    }

    @Override
    @Transactional(readOnly = true)
    public List<CategorySpendSummary> getCategorySummary(
            Long userId,
            CategoryType type,
            LocalDate startDate,
            LocalDate endDate
    ) {
        return expenseRepo.sumByCategoryBetweenDates(userId, type, startDate, endDate);
    }

    @Override
    @Transactional(readOnly = true)
    public BigDecimal getTotalByType(
            Long userId,
            CategoryType type,
            LocalDate startDate,
            LocalDate endDate
    ) {
        return expenseRepo.sumTotalByTypeBetweenDates(userId, type, startDate, endDate);
    }


    private Expense findOwnedExpense(Long userId, Long expenseId) {
        return expenseRepo.findByIdAndUser_UserId(expenseId, userId)
                .orElseThrow(() -> new ResourceNotFoundException("Expense not found with id: " + expenseId));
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