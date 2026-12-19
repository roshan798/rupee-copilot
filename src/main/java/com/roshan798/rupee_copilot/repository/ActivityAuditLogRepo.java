package com.roshan798.rupee_copilot.repository;

import com.roshan798.rupee_copilot.entity.ActivityAuditLog;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.time.Instant;

public interface ActivityAuditLogRepo extends JpaRepository<ActivityAuditLog, Long> {

    Page<ActivityAuditLog> findAllByUserIdOrderByTimestampDesc(Long userId, Pageable pageable);

    @Modifying
    @Query("DELETE FROM ActivityAuditLog a WHERE a.timestamp < :cutoff")
    int deleteOlderThan(@Param("cutoff") Instant cutoff);
}