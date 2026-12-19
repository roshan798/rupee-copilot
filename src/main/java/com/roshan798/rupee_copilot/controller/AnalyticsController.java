package com.roshan798.rupee_copilot.controller;

import com.roshan798.rupee_copilot.dto.ApiResponse;
import com.roshan798.rupee_copilot.dto.DashboardSummaryResponse;
import com.roshan798.rupee_copilot.security.CustomUserDetails;
import com.roshan798.rupee_copilot.service.AnalyticsService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@Slf4j
@RestController
@RequestMapping("/api/v1/analytics")
@RequiredArgsConstructor
public class AnalyticsController {

    private final AnalyticsService analyticsService;

    @GetMapping("/summary")
    public ResponseEntity<ApiResponse<DashboardSummaryResponse>> getDashboardSummary(
            @AuthenticationPrincipal CustomUserDetails principal,
            @RequestParam Integer month,
            @RequestParam Integer year
    ) {
        log.info("GET /api/v1/analytics/summary for userId={}, {}/{}",
                principal.getUserId(), month, year);
        DashboardSummaryResponse summary = analyticsService.getDashboardSummary(
                principal.getUserId(), month, year
        );
        return ResponseEntity.ok(ApiResponse.ok("Dashboard summary fetched successfully", summary));
    }
}