package com.roshan798.rupee_copilot.repository;

import com.roshan798.rupee_copilot.entity.AiUsageLimit;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Optional;

public interface AiUsageLimitRepository extends JpaRepository<AiUsageLimit, Long> {
    Optional<AiUsageLimit> findByUserId(Long userId);
    Optional<AiUsageLimit> findByUserIdIsNull();
}