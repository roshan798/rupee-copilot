package com.roshan798.rupee_copilot.repository;

import com.roshan798.rupee_copilot.entity.CopilotChatMessage;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;

public interface CopilotChatMessageRepo extends JpaRepository<CopilotChatMessage, Long> {

    // Fetch the newest N messages (caller reverses list for chronological LLM prompt order)
    List<CopilotChatMessage> findByConversationKeyOrderByCreatedAtDescIdDesc(
            String conversationKey, Pageable pageable
    );

    // Full history for GET /conversations/{conversationId}/messages
    List<CopilotChatMessage> findByConversationKeyOrderByCreatedAtAscIdAsc(
            String conversationKey
    );

    @Modifying
    @Query("DELETE FROM CopilotChatMessage m WHERE m.conversationKey = :key")
    void deleteByConversationKey(@Param("key") String conversationKey);
}