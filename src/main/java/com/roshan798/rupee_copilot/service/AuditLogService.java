package com.roshan798.rupee_copilot.service;

import com.roshan798.rupee_copilot.entity.ActivityAuditLog;
import com.roshan798.rupee_copilot.repository.ActivityAuditLogRepo;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.scheduling.annotation.Async;
import org.springframework.stereotype.Service;

@Slf4j
@Service
@RequiredArgsConstructor
public class AuditLogService {

    private final ActivityAuditLogRepo auditLogRepo;

    @Async
    public void saveAsync(ActivityAuditLog entry) {
        try {
            auditLogRepo.save(entry);
            log.debug("Saved audit log action={} userId={} entityType={} entityId={}",
                    entry.getAction(), entry.getUserId(), entry.getEntityType(), entry.getEntityId());
        } catch (Exception ex) {
            log.error("Failed to persist audit log action={}: {}", entry.getAction(), ex.getMessage());
        }
    }
}