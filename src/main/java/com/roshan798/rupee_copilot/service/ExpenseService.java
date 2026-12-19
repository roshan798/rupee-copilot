package com.roshan798.rupee_copilot.service;

import com.roshan798.rupee_copilot.dto.CategorySpendSummary;
import com.roshan798.rupee_copilot.dto.CreateExpenseRequest;
import com.roshan798.rupee_copilot.dto.ExpenseResponse;
import com.roshan798.rupee_copilot.dto.UpdateExpenseRequest;
import com.roshan798.rupee_copilot.entity.CategoryType;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;

public interface ExpenseService {

    ExpenseResponse createExpense(Long userId, CreateExpenseRequest request);

    ExpenseResponse getExpenseById(Long userId, Long expenseId);

    Page<ExpenseResponse> getExpenses(
            Long userId,
            Integer month,
            Integer year,
            Long categoryId,
            Pageable pageable
    );

    ExpenseResponse updateExpense(Long userId, Long expenseId, UpdateExpenseRequest request);

    void deleteExpense(Long userId, Long expenseId);

    // Analytics helpers wired directly to your ExpenseRepo queries
    List<CategorySpendSummary> getCategorySummary(
            Long userId,
            CategoryType type,
            LocalDate startDate,
            LocalDate endDate
    );

    BigDecimal getTotalByType(
            Long userId,
            CategoryType type,
            LocalDate startDate,
            LocalDate endDate
    );
}