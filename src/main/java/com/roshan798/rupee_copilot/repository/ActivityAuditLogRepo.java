package com.roshan798.rupee_copilot.repository;

import com.roshan798.rupee_copilot.entity.ActivityAuditLog;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;

public interface ActivityAuditLogRepo extends JpaRepository<ActivityAuditLog, Long> {

    Page<ActivityAuditLog> findAllByUserIdOrderByTimestampDesc(Long userId, Pageable pageable);
}