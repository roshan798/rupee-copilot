package com.roshan798.rupee_copilot.service;

import com.roshan798.rupee_copilot.entity.AiUsageLimit;
import com.roshan798.rupee_copilot.repository.AiUsageLimitRepository;
import com.roshan798.rupee_copilot.repository.AiUsageLogRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.cache.annotation.CacheEvict;
import org.springframework.cache.annotation.Cacheable;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.web.server.ResponseStatusException;

import java.time.Instant;
import java.time.temporal.ChronoUnit;

@Service
@RequiredArgsConstructor
public class AiUsageLimitService {

    private static final long FALLBACK_DAILY_LIMIT = 50_000L;
    private static final long FALLBACK_MONTHLY_LIMIT = 500_000L;

    private final AiUsageLimitRepository limitRepository;
    private final AiUsageLogRepository usageLogRepository;

    /**
     * Resolves per-user override first, falling back to the global default row (userId = null).
     * Cached in Caffeine (configure a short TTL, e.g. 1-2 min) so DB edits apply quickly.
     */
    @Cacheable(value = "aiLimits", key = "#userId")
    public AiUsageLimit resolveLimit(Long userId) {
        return limitRepository.findByUserId(userId)
                .or(limitRepository::findByUserIdIsNull)
                .orElseGet(() -> AiUsageLimit.builder()
                        .dailyTokenLimit(FALLBACK_DAILY_LIMIT)
                        .monthlyTokenLimit(FALLBACK_MONTHLY_LIMIT)
                        .enabled(true)
                        .build());
    }

    /**
     * Throws 429 Too Many Requests if the user exceeded their daily or monthly token quota.
     */
    public void assertWithinQuota(Long userId) {
        AiUsageLimit limit = resolveLimit(userId);
        if (!limit.isEnabled()) {
            return;
        }

        Instant now = Instant.now();
        long dailyUsed = usageLogRepository.sumTotalTokensByUserSince(
                userId, now.minus(1, ChronoUnit.DAYS)
        );
        if (dailyUsed >= limit.getDailyTokenLimit()) {
            throw new ResponseStatusException(
                    HttpStatus.TOO_MANY_REQUESTS,
                    "Daily AI token limit reached. Please try again tomorrow."
            );
        }

        long monthlyUsed = usageLogRepository.sumTotalTokensByUserSince(
                userId, now.minus(30, ChronoUnit.DAYS)
        );
        if (monthlyUsed >= limit.getMonthlyTokenLimit()) {
            throw new ResponseStatusException(
                    HttpStatus.TOO_MANY_REQUESTS,
                    "Monthly AI token limit reached."
            );
        }
    }

    @CacheEvict(value = "aiLimits", allEntries = true)
    public void evictCache() {
        // Call after updating limits via an admin API for immediate effect
    }
}