package com.roshan798.rupee_copilot.service;

import com.roshan798.rupee_copilot.dto.DashboardSummaryResponse;

public interface AnalyticsService {

    DashboardSummaryResponse getDashboardSummary(Long userId, Integer month, Integer year);
}