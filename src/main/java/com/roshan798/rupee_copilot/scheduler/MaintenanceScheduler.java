package com.roshan798.rupee_copilot.scheduler;

import com.roshan798.rupee_copilot.repository.ActivityAuditLogRepo;
import com.roshan798.rupee_copilot.repository.RefreshTokenRepo;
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
public class MaintenanceScheduler {

    private final RefreshTokenRepo refreshTokenRepo;
    private final ActivityAuditLogRepo auditLogRepo;

    // Runs daily at 03:00 AM
    @Scheduled(cron = "0 0 3 * * *")
    @Transactional
    public void cleanupOldRecords() {
        Instant now = Instant.now();
        Instant auditCutoff = now.minus(90, ChronoUnit.DAYS);

        int deletedTokens = refreshTokenRepo.deleteExpiredOrRevoked(now);
        int deletedAudits = auditLogRepo.deleteOlderThan(auditCutoff);

        log.info("Maintenance cleanup complete: deletedTokens={}, deletedAuditLogs={}",
                deletedTokens, deletedAudits);
    }
}