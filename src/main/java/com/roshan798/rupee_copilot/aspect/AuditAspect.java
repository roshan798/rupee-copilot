package com.roshan798.rupee_copilot.aspect;

import com.roshan798.rupee_copilot.entity.ActivityAuditLog;
import com.roshan798.rupee_copilot.security.CustomUserDetails;
import com.roshan798.rupee_copilot.service.AuditLogService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.aspectj.lang.JoinPoint;
import org.aspectj.lang.annotation.AfterReturning;
import org.aspectj.lang.annotation.Aspect;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Component;

import java.util.Arrays;

@Slf4j
@Aspect
@Component
@RequiredArgsConstructor
public class AuditAspect {

    private final AuditLogService auditLogService;

    @AfterReturning(pointcut = "@annotation(auditable)", returning = "result")
    public void logActivity(JoinPoint joinPoint, Auditable auditable, Object result) {
        Long userId = resolveCurrentUserId(joinPoint.getArgs());
        Long entityId = extractEntityId(result, joinPoint.getArgs());

        String details = String.format("Method=%s.%s",
                joinPoint.getSignature().getDeclaringType().getSimpleName(),
                joinPoint.getSignature().getName());

        ActivityAuditLog entry = ActivityAuditLog.builder()
                .userId(userId)
                .action(auditable.action())
                .entityType(auditable.entityType().isBlank() ? null : auditable.entityType())
                .entityId(entityId)
                .details(details)
                .build();

        auditLogService.saveAsync(entry);
    }

    private Long resolveCurrentUserId(Object[] args) {
        Authentication auth = SecurityContextHolder.getContext().getAuthentication();
        if (auth != null && auth.getPrincipal() instanceof CustomUserDetails principal) {
            return principal.getUserId();
        }
        // Fallback: first Long argument (matches your service convention: (Long userId, ...))
        if (args.length > 0 && args[0] instanceof Long firstArg) {
            return firstArg;
        }
        return null;
    }

    private Long extractEntityId(Object result, Object[] args) {
        if (result != null) {
            for (String getter : new String[]{"id", "budgetId", "getId"}) {
                try {
                    Object value = result.getClass().getMethod(getter).invoke(result);
                    if (value instanceof Long id) {
                        return id;
                    }
                } catch (Exception ignored) {
                    // Try next accessor
                }
            }
        }
        // Fallback for void methods like deleteExpense(Long userId, Long expenseId)
        return Arrays.stream(args)
                .skip(1)
                .filter(Long.class::isInstance)
                .map(Long.class::cast)
                .findFirst()
                .orElse(null);
    }
}