package com.roshan798.rupee_copilot.service;

import com.roshan798.rupee_copilot.entity.AiUsageLog;
import com.roshan798.rupee_copilot.repository.AiUsageLogRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.scheduling.annotation.Async;
import org.springframework.stereotype.Service;

@Slf4j
@Service
@RequiredArgsConstructor
public class AiUsageService {

    private final AiUsageLogRepository aiUsageLogRepository;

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