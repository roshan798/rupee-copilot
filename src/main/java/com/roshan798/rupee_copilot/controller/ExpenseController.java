package com.roshan798.rupee_copilot.controller;

import com.roshan798.rupee_copilot.dto.ApiResponse;
import com.roshan798.rupee_copilot.dto.CategorySpendSummary;
import com.roshan798.rupee_copilot.dto.CreateExpenseRequest;
import com.roshan798.rupee_copilot.dto.ExpenseResponse;
import com.roshan798.rupee_copilot.dto.UpdateExpenseRequest;
import com.roshan798.rupee_copilot.entity.CategoryType;
import com.roshan798.rupee_copilot.security.CustomUserDetails;
import com.roshan798.rupee_copilot.service.ExpenseService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springdoc.core.annotations.ParameterObject;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.data.web.PageableDefault;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;

@Slf4j
@RestController
@RequestMapping("/api/v1/expenses")
@RequiredArgsConstructor
public class ExpenseController {

    private final ExpenseService expenseService;

    @PostMapping
    public ResponseEntity<ApiResponse<ExpenseResponse>> createExpense(
            @AuthenticationPrincipal CustomUserDetails principal,
            @Valid @RequestBody CreateExpenseRequest request
    ) {
        log.info("POST /api/v1/expenses for userId={}, amount={}", principal.getUserId(), request.amount());
        ExpenseResponse created = expenseService.createExpense(principal.getUserId(), request);
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(ApiResponse.ok("Expense created successfully", created));
    }

    @GetMapping
    public ResponseEntity<ApiResponse<Page<ExpenseResponse>>> getExpenses(
            @AuthenticationPrincipal CustomUserDetails principal,
            @RequestParam(required = false) Integer month,
            @RequestParam(required = false) Integer year,
            @RequestParam(required = false) Long categoryId,
            @ParameterObject
            @PageableDefault(size = 20, sort = "transactionDate", direction = Sort.Direction.DESC) Pageable pageable
    ) {
        log.info("GET /api/v1/expenses for userId={}, month={}, year={}, categoryId={}",
                principal.getUserId(), month, year, categoryId);
        Page<ExpenseResponse> page = expenseService.getExpenses(
                principal.getUserId(), month, year, categoryId, pageable
        );
        return ResponseEntity.ok(ApiResponse.ok("Expenses fetched successfully", page));
    }

    @GetMapping("/{expenseId}")
    public ResponseEntity<ApiResponse<ExpenseResponse>> getExpenseById(
            @AuthenticationPrincipal CustomUserDetails principal,
            @PathVariable Long expenseId
    ) {
        log.info("GET /api/v1/expenses/{} for userId={}", expenseId, principal.getUserId());
        ExpenseResponse expense = expenseService.getExpenseById(principal.getUserId(), expenseId);
        return ResponseEntity.ok(ApiResponse.ok("Expense fetched successfully", expense));
    }

    @PutMapping("/{expenseId}")
    public ResponseEntity<ApiResponse<ExpenseResponse>> updateExpense(
            @AuthenticationPrincipal CustomUserDetails principal,
            @PathVariable Long expenseId,
            @Valid @RequestBody UpdateExpenseRequest request
    ) {
        log.info("PUT /api/v1/expenses/{} for userId={}", expenseId, principal.getUserId());
        ExpenseResponse updated = expenseService.updateExpense(principal.getUserId(), expenseId, request);
        return ResponseEntity.ok(ApiResponse.ok("Expense updated successfully", updated));
    }

    @DeleteMapping("/{expenseId}")
    public ResponseEntity<ApiResponse<Void>> deleteExpense(
            @AuthenticationPrincipal CustomUserDetails principal,
            @PathVariable Long expenseId
    ) {
        log.info("DELETE /api/v1/expenses/{} for userId={}", expenseId, principal.getUserId());
        expenseService.deleteExpense(principal.getUserId(), expenseId);
        return ResponseEntity.ok(ApiResponse.ok("Expense deleted successfully", null));
    }

    // ==================== ANALYTICS ENDPOINTS ====================

    @GetMapping("/summary/by-category")
    public ResponseEntity<ApiResponse<List<CategorySpendSummary>>> getCategorySummary(
            @AuthenticationPrincipal CustomUserDetails principal,
            @RequestParam CategoryType type,
            @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate startDate,
            @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate endDate
    ) {
        log.info("GET /api/v1/expenses/summary/by-category for userId={}, type={}, {} to {}",
                principal.getUserId(), type, startDate, endDate);
        List<CategorySpendSummary> summary = expenseService.getCategorySummary(
                principal.getUserId(), type, startDate, endDate
        );
        return ResponseEntity.ok(ApiResponse.ok("Category summary fetched successfully", summary));
    }

    @GetMapping("/summary/total")
    public ResponseEntity<ApiResponse<BigDecimal>> getTotalByType(
            @AuthenticationPrincipal CustomUserDetails principal,
            @RequestParam CategoryType type,
            @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate startDate,
            @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate endDate
    ) {
        log.info("GET /api/v1/expenses/summary/total for userId={}, type={}, {} to {}",
                principal.getUserId(), type, startDate, endDate);
        BigDecimal total = expenseService.getTotalByType(
                principal.getUserId(), type, startDate, endDate
        );
        return ResponseEntity.ok(ApiResponse.ok("Total calculated successfully", total));
    }
}