package com.roshan798.rupee_copilot.job;

import com.roshan798.rupee_copilot.repository.AiExecutionStepRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.time.temporal.ChronoUnit;

@Slf4j
@Component
@RequiredArgsConstructor
public class AiExecutionStepCleanupJob {

    private final AiExecutionStepRepository stepRepository;

    // Runs daily at 3:00 AM server time
    @Scheduled(cron = "0 0 3 * * *")
    @Transactional
    public void purgeExpiredSteps() {
        Instant cutoff = Instant.now().minus(7, ChronoUnit.DAYS);
        int deleted = stepRepository.deleteOlderThan(cutoff);
        if (deleted > 0) {
            log.info("Purged {} expired ai_execution_steps rows older than 7 days", deleted);
        }
    }
}