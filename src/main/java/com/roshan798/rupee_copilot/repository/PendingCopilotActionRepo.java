package com.roshan798.rupee_copilot.repository;

import com.roshan798.rupee_copilot.entity.PendingCopilotAction;
import com.roshan798.rupee_copilot.entity.PendingCopilotAction.ActionStatus;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.time.Instant;
import java.util.Optional;
import java.util.UUID;

public interface PendingCopilotActionRepo extends JpaRepository<PendingCopilotAction, UUID> {

    Optional<PendingCopilotAction> findByIdAndUserId(UUID id, Long userId);

    // Atomic state transition prevents double-click duplicate ledger writes
    @Modifying
    @Query("""
        UPDATE PendingCopilotAction a
           SET a.status = :newStatus
         WHERE a.id = :id
           AND a.userId = :userId
           AND a.status = 'PENDING'
           AND a.expiresAt > :now
        """)
    int transitionFromPending(
            @Param("id") UUID id,
            @Param("userId") Long userId,
            @Param("newStatus") ActionStatus newStatus,
            @Param("now") Instant now
    );
}