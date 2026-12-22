package com.roshan798.rupee_copilot.service;

import com.roshan798.rupee_copilot.dto.copilot.AiUsageBreakdownDto;
import com.roshan798.rupee_copilot.dto.copilot.AiUsageSummaryResponse;
import com.roshan798.rupee_copilot.entity.AiUsageLog;
import com.roshan798.rupee_copilot.repository.AiUsageLogRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.scheduling.annotation.Async;
import org.springframework.stereotype.Service;

import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.List;

@Slf4j
@Service
@RequiredArgsConstructor
public class AiUsageService {

    private final AiUsageLogRepository aiUsageLogRepository;

    public AiUsageSummaryResponse getUserUsageSummary(Long userId, int days) {
        int clampedDays = Math.clamp(days, 1, 365);
        Instant since = Instant.now().minus(clampedDays, ChronoUnit.DAYS);

        long totalTokens = aiUsageLogRepository.sumTotalTokensByUserSince(userId, since);
        List<AiUsageBreakdownDto> breakdown = aiUsageLogRepository
                .summarizeUsageByAgentAndModel(userId, since)
                .stream()
                .map(row -> new AiUsageBreakdownDto(
                        (String) row[0],
                        (String) row[1],
                        ((Number) row[2]).longValue(),
                        ((Number) row[3]).longValue(),
                        ((Number) row[4]).longValue()
                ))
                .toList();

        return new AiUsageSummaryResponse(clampedDays, since, totalTokens, breakdown);
    }

    @Async
    public void recordAsync(AiUsageLog usageLog) {
        try {
            aiUsageLogRepository.save(usageLog);
            log.debug("Recorded AI usage: userId={}, agent={}, model={}, totalTokens={}, status={}",
                    usageLog.getUserId(), usageLog.getAgentName(), usageLog.getModelName(),
                    usageLog.getTotalTokens(), usageLog.getStatus());
        } catch (Exception ex) {
            // Never break the user's chat response if usage logging fails
            log.error("Failed to persist AI usage log for userId={}, agent={}: {}",
                    usageLog.getUserId(), usageLog.getAgentName(), ex.getMessage());
        }
    }
}