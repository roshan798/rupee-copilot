package com.roshan798.rupee_copilot.controller;

import com.roshan798.rupee_copilot.dto.ApiResponse;
import com.roshan798.rupee_copilot.dto.BudgetStatusResponse;
import com.roshan798.rupee_copilot.dto.SetBudgetRequest;
import com.roshan798.rupee_copilot.security.CustomUserDetails;
import com.roshan798.rupee_copilot.service.BudgetService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@Slf4j
@RestController
@RequestMapping("/api/v1/budgets")
@RequiredArgsConstructor
public class BudgetController {

    private final BudgetService budgetService;

    @PostMapping
    public ResponseEntity<ApiResponse<BudgetStatusResponse>> setOrUpdateBudget(
            @AuthenticationPrincipal CustomUserDetails principal,
            @Valid @RequestBody SetBudgetRequest request
    ) {
        log.info("POST /api/v1/budgets for userId={}, {}/{}",
                principal.getUserId(), request.month(), request.year());
        BudgetStatusResponse response = budgetService.setOrUpdateBudget(principal.getUserId(), request);
        return ResponseEntity.ok(ApiResponse.ok("Budget saved successfully", response));
    }

    @GetMapping("/status")
    public ResponseEntity<ApiResponse<List<BudgetStatusResponse>>> getBudgetStatus(
            @AuthenticationPrincipal CustomUserDetails principal,
            @RequestParam Integer month,
            @RequestParam Integer year
    ) {
        log.info("GET /api/v1/budgets/status for userId={}, {}/{}",
                principal.getUserId(), month, year);
        List<BudgetStatusResponse> statuses = budgetService.getBudgetStatus(principal.getUserId(), month, year);
        return ResponseEntity.ok(ApiResponse.ok("Budget status fetched successfully", statuses));
    }
}