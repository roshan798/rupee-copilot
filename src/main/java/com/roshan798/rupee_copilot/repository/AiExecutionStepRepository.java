package com.roshan798.rupee_copilot.repository;

import com.roshan798.rupee_copilot.entity.AiExecutionStep;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.time.Instant;
import java.util.Collection;
import java.util.List;

public interface AiExecutionStepRepository extends JpaRepository<AiExecutionStep, Long> {

    List<AiExecutionStep> findByMessageIdOrderByStepOrderAsc(Long messageId);

    List<AiExecutionStep> findByMessageIdInOrderByMessageIdAscStepOrderAsc(Collection<Long> messageIds);

    @Modifying
    @Query("DELETE FROM AiExecutionStep s WHERE s.createdAt < :cutoff")
    int deleteOlderThan(@Param("cutoff") Instant cutoff);
}