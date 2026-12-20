package com.roshan798.rupee_copilot.rag;

import com.roshan798.rupee_copilot.dto.CategorySpendSummary;
import com.roshan798.rupee_copilot.entity.CategoryType;
import com.roshan798.rupee_copilot.entity.MonthlyBudget;
import com.roshan798.rupee_copilot.repository.ExpenseRepo;
import com.roshan798.rupee_copilot.repository.MonthlyBudgetRepo;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.ai.chat.model.ToolContext;
import org.springframework.ai.tool.annotation.Tool;
import org.springframework.ai.tool.annotation.ToolParam;
import org.springframework.stereotype.Component;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;
import java.util.Optional;

@Slf4j
@Component
@RequiredArgsConstructor
public class FinanceCopilotTools {

    private final ExpenseRepo expenseRepo;
    private final MonthlyBudgetRepo budgetRepo;

    @Tool(description = "Get exact total spending grouped by category for a given month and year from live PostgreSQL records. Always use this tool for spending totals, comparisons, or category math.")
    public String getMonthlySpendingByCategory(
            @ToolParam(description = "Month number from 1 to 12") int month,
            @ToolParam(description = "4-digit year, e.g. 2026") int year,
            ToolContext toolContext
    ) {
        Long userId = extractUserId(toolContext);
        if (month < 1 || month > 12) {
            return "Invalid month: month must be between 1 and 12.";
        }
        if (year < 1 || year > 9999) {
            return "Invalid year: year must be a valid 4-digit year.";
        }
        LocalDate start = LocalDate.of(year, month, 1);
        LocalDate end = start.withDayOfMonth(start.lengthOfMonth());

        log.debug("Tool getMonthlySpendingByCategory called for userId={}, {}/{}", userId, month, year);

        List<CategorySpendSummary> breakdown = expenseRepo.sumByCategoryBetweenDates(userId, CategoryType.EXPENSE, start, end);
        if (breakdown.isEmpty()) {
            return "No expenses found for " + month + "/" + year + ".";
        }
        return breakdown.toString();
    }

    @Tool(description = "Get exact monthly budget limit, total spent, and remaining budget for a given month and year. Always use this tool when asked how much budget is left.")
    public String getRemainingBudget(
            @ToolParam(description = "Month number from 1 to 12") int month,
            @ToolParam(description = "4-digit year, e.g. 2026") int year,
            ToolContext toolContext
    ) {
        Long userId = extractUserId(toolContext);
        log.debug("Tool getRemainingBudget called for userId={}, {}/{}", userId, month, year);

        if (month < 1 || month > 12) {
            return "Invalid month: month must be between 1 and 12.";
        }
        if (year < 1 || year > 9999) {
            return "Invalid year: year must be a valid 4-digit year.";
        }

        // Uses your overall budget row (categoryId IS NULL) for the month/year
        Optional<MonthlyBudget> overallBudget =
                budgetRepo.findByUser_UserIdAndCategoryIsNullAndMonthAndYear(userId, month, year);
        if (overallBudget.isEmpty()) {
            return "No overall budget is configured for " + month + "/" + year + ".";
        }
        BigDecimal budgetLimit = overallBudget.get().getLimitAmount();

        LocalDate start = LocalDate.of(year, month, 1);
        LocalDate end = start.withDayOfMonth(start.lengthOfMonth());
        BigDecimal totalSpent = expenseRepo.sumTotalByTypeBetweenDates(userId, CategoryType.EXPENSE, start, end);
        if (totalSpent == null) totalSpent = BigDecimal.ZERO;

        BigDecimal remaining = budgetLimit.subtract(totalSpent);
        return String.format(
                "Month: %d/%d | Budget Limit: ₹%s | Total Spent: ₹%s | Remaining: ₹%s",
                month, year, budgetLimit, totalSpent, remaining
        );
    }

    private Long extractUserId(ToolContext toolContext) {
        Object val = toolContext.getContext().get("userId");
        if (val == null) {
            throw new IllegalStateException("Missing authenticated userId in ToolContext");
        }
        return Long.parseLong(val.toString());
    }
}