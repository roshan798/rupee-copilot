package com.roshan798.rupee_copilot.controller;

import com.roshan798.rupee_copilot.dto.ApiResponse;
import com.roshan798.rupee_copilot.dto.copilot.ConversationSummaryDto;
import com.roshan798.rupee_copilot.dto.copilot.CopilotAskRequest;
import com.roshan798.rupee_copilot.dto.copilot.CopilotAskResponse;
import com.roshan798.rupee_copilot.dto.copilot.CopilotMessageDto;
import com.roshan798.rupee_copilot.security.CustomUserDetails;
import com.roshan798.rupee_copilot.service.CopilotService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.http.codec.ServerSentEvent;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;
import reactor.core.publisher.Flux;

import java.util.List;
import java.util.Map;
import java.util.UUID;

@Slf4j
@RestController
@RequestMapping("/api/v1/copilot")
@RequiredArgsConstructor
public class CopilotController {

    private final CopilotService copilotService;


    @PostMapping("/ask")
    public ResponseEntity<ApiResponse<CopilotAskResponse>> ask(
            @AuthenticationPrincipal CustomUserDetails principal,
            @Valid @RequestBody CopilotAskRequest request
    ) {
        log.info("POST /api/v1/copilot/ask for userId={}, conversationId={}",
                principal.getUserId(), request.conversationId());
        CopilotAskResponse response = copilotService.ask(principal.getUserId(), request);
        return ResponseEntity.ok(ApiResponse.ok("Copilot response generated", response));
    }

    @PostMapping(value = "/ask/stream", produces = MediaType.TEXT_EVENT_STREAM_VALUE)
    public Flux<ServerSentEvent<String>> askStream(
            @AuthenticationPrincipal CustomUserDetails principal,
            @Valid @RequestBody CopilotAskRequest request
    ) {
        log.info("POST /api/v1/copilot/ask/stream for userId={}, conversationId={}",
                principal.getUserId(), request.conversationId());
        return copilotService.askStream(principal.getUserId(), request);
    }

    @PostMapping("/actions/{actionId}/confirm")
    public ResponseEntity<ApiResponse<Map<String, ?>>> confirmAction(
            @AuthenticationPrincipal CustomUserDetails principal,
            @PathVariable UUID actionId
    ) {
        log.info("POST /api/v1/copilot/actions/{}/confirm for userId={}",
                actionId, principal.getUserId());
        Map<String, Object> result = copilotService.confirmAction(principal.getUserId(), actionId);
        return ResponseEntity.ok(ApiResponse.ok("Action confirmed successfully", result));
    }

    @PostMapping("/actions/{actionId}/cancel")
    public ResponseEntity<ApiResponse<Map<String, ?>>> cancelAction(
            @AuthenticationPrincipal CustomUserDetails principal,
            @PathVariable UUID actionId
    ) {
        log.info("POST /api/v1/copilot/actions/{}/cancel for userId={}",
                actionId, principal.getUserId());
        Map<String, Object> result = copilotService.cancelAction(principal.getUserId(), actionId);
        return ResponseEntity.ok(ApiResponse.ok("Action cancelled successfully", result));
    }

    @GetMapping("/conversations/{conversationId}/messages")
    public ResponseEntity<ApiResponse<List<CopilotMessageDto>>> getMessages(
            @AuthenticationPrincipal CustomUserDetails principal,
            @PathVariable String conversationId
    ) {
        log.info("GET /api/v1/copilot/conversations/{}/messages for userId={}",
                conversationId, principal.getUserId());
        List<CopilotMessageDto> messages =
                copilotService.getConversationMessages(principal.getUserId(), conversationId);
        return ResponseEntity.ok(ApiResponse.ok("Conversation messages fetched successfully", messages));
    }

    @GetMapping("/conversations")
    public ResponseEntity<ApiResponse<List<ConversationSummaryDto>>> getConversations(
            @AuthenticationPrincipal CustomUserDetails principal
    ) {
        log.info("GET /api/v1/copilot/conversations for userId={}", principal.getUserId());
        List<ConversationSummaryDto> conversations = copilotService.getConversations(principal.getUserId());
        return ResponseEntity.ok(ApiResponse.ok("Conversations fetched successfully", conversations));
    }

    @DeleteMapping("/conversations/{conversationId}")
    public ResponseEntity<ApiResponse<Void>> deleteConversation(
            @AuthenticationPrincipal CustomUserDetails principal,
            @PathVariable String conversationId
    ) {
        log.info("DELETE /api/v1/copilot/conversations/{} for userId={}", conversationId, principal.getUserId());
        copilotService.deleteConversation(principal.getUserId(), conversationId);
        return ResponseEntity.ok(ApiResponse.ok("Conversation deleted successfully", null));
    }
}