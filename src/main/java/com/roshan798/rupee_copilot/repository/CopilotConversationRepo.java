package com.roshan798.rupee_copilot.repository;

import com.roshan798.rupee_copilot.entity.CopilotConversation;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface CopilotConversationRepo extends JpaRepository<CopilotConversation, UUID> {

    List<CopilotConversation> findByUserIdOrderByUpdatedAtDesc(Long userId);

    Optional<CopilotConversation> findByIdAndUserId(UUID id, Long userId);
}