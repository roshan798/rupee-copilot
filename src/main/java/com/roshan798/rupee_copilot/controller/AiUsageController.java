package com.roshan798.rupee_copilot.controller;

import com.roshan798.rupee_copilot.dto.copilot.AiUsageSummaryResponse;
import com.roshan798.rupee_copilot.security.CustomUserDetails;
import com.roshan798.rupee_copilot.service.AiUsageService;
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
@RequestMapping("/api/copilot/usage")
@RequiredArgsConstructor
public class AiUsageController {

    private final AiUsageService aiUsageService;

    @GetMapping
    public ResponseEntity<AiUsageSummaryResponse> getUserUsageSummary(
            @AuthenticationPrincipal CustomUserDetails principal,
            @RequestParam(defaultValue = "30") int days
    ) {
        log.info("GET /api/copilot/usage for userId={}, days={}", principal.getUserId(), days);
        return ResponseEntity.ok(aiUsageService.getUserUsageSummary(principal.getUserId(), days));
    }
}
