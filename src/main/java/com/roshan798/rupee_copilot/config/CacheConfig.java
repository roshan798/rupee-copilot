package com.roshan798.rupee_copilot.config;

import com.github.benmanes.caffeine.cache.Caffeine;
import org.springframework.cache.CacheManager;
import org.springframework.cache.annotation.EnableCaching;
import org.springframework.cache.caffeine.CaffeineCacheManager;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.scheduling.annotation.EnableAsync;
import org.springframework.scheduling.annotation.EnableScheduling;

import java.time.Duration;
import java.util.List;
import java.util.concurrent.TimeUnit;

@Configuration
@EnableCaching
@EnableScheduling
@EnableAsync
public class CacheConfig {

    public static final String DASHBOARD_SUMMARY_CACHE = "dashboardSummary";
    public static final String AI_LIMITS_CACHE = "aiLimits";

    @Bean
    public CacheManager cacheManager() {
        CaffeineCacheManager cacheManager = new CaffeineCacheManager();

        // 1. Set default builder FIRST (for dashboardSummary and any future caches)
        cacheManager.setCaffeine(Caffeine.newBuilder()
                .expireAfterWrite(10, TimeUnit.MINUTES)
                .maximumSize(1000)
                .recordStats());

        // 2. Declare standard caches so they inherit the 10-min builder above
        cacheManager.setCacheNames(List.of(DASHBOARD_SUMMARY_CACHE));

        // 3. Register custom short-TTL cache for dynamic DB-driven AI limits
        cacheManager.registerCustomCache(AI_LIMITS_CACHE, Caffeine.newBuilder()
                .expireAfterWrite(Duration.ofMinutes(2))
                .maximumSize(1000)
                .recordStats()
                .build());

        return cacheManager;
    }
}