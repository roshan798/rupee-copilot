package com.roshan798.rupee_copilot.service;

import com.roshan798.rupee_copilot.dto.BudgetStatusResponse;
import com.roshan798.rupee_copilot.dto.SetBudgetRequest;

import java.util.List;

public interface BudgetService {

    BudgetStatusResponse setOrUpdateBudget(Long userId, SetBudgetRequest request);

    List<BudgetStatusResponse> getBudgetStatus(Long userId, Integer month, Integer year);
}