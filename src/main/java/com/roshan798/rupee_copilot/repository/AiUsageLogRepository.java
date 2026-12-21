package com.roshan798.rupee_copilot.repository;

import com.roshan798.rupee_copilot.entity.AiUsageLog;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.time.Instant;
import java.util.List;

public interface AiUsageLogRepository extends JpaRepository<AiUsageLog, Long> {

    @Query("""
        SELECT COALESCE(SUM(u.totalTokens), 0)
        FROM AiUsageLog u
        WHERE u.userId = :userId
          AND u.createdAt >= :since
    """)
    long sumTotalTokensByUserSince(@Param("userId") Long userId, @Param("since") Instant since);

    @Query("""
        SELECT u.agentName, u.modelName,
               COALESCE(SUM(u.promptTokens), 0),
               COALESCE(SUM(u.completionTokens), 0),
               COALESCE(SUM(u.totalTokens), 0)
        FROM AiUsageLog u
        WHERE u.userId = :userId
          AND u.createdAt >= :since
        GROUP BY u.agentName, u.modelName
    """)
    List<Object[]> summarizeUsageByAgentAndModel(@Param("userId") Long userId, @Param("since") Instant since);
}