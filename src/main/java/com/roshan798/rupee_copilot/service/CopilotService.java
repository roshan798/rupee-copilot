package com.roshan798.rupee_copilot.service;

import com.roshan798.rupee_copilot.dto.copilot.ConversationSummaryDto;
import com.roshan798.rupee_copilot.dto.copilot.CopilotAskRequest;
import com.roshan798.rupee_copilot.dto.copilot.CopilotAskResponse;
import com.roshan798.rupee_copilot.dto.copilot.CopilotMessageDto;
import org.springframework.http.codec.ServerSentEvent;
import reactor.core.publisher.Flux;

import java.util.List;
import java.util.Map;
import java.util.UUID;

public interface CopilotService {

    CopilotAskResponse ask(Long userId, CopilotAskRequest request);

    Map<String, Object> confirmAction(Long userId, UUID actionId);

    Map<String, Object> cancelAction(Long userId, UUID actionId);

    List<CopilotMessageDto> getConversationMessages(Long userId, String conversationId);

    List<ConversationSummaryDto> getConversations(Long userId);

    void deleteConversation(Long userId, String conversationId);

    Flux<ServerSentEvent<String>> askStream(Long userId, CopilotAskRequest request);
}