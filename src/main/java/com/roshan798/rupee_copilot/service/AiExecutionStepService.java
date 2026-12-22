package com.roshan798.rupee_copilot.service;

import com.roshan798.rupee_copilot.dto.copilot.ExecutionStepDto;
import com.roshan798.rupee_copilot.entity.AiExecutionStep;
import com.roshan798.rupee_copilot.repository.AiExecutionStepRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.scheduling.annotation.Async;
import org.springframework.stereotype.Service;

import java.util.ArrayList;
import java.util.Collection;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.stream.Collectors;

@Slf4j
@Service
@RequiredArgsConstructor
public class AiExecutionStepService {

    private final AiExecutionStepRepository stepRepository;

    @Async
    public void saveStepsAsync(
            Long userId,
            String conversationId,
            Long messageId,
            List<ExecutionStepDto> steps
    ) {
        if (steps == null || steps.isEmpty() || messageId == null) {
            return;
        }
        try {
            List<AiExecutionStep> entities = new ArrayList<>(steps.size());
            for (int i = 0; i < steps.size(); i++) {
                ExecutionStepDto s = steps.get(i);
                entities.add(AiExecutionStep.builder()
                        .userId(userId)
                        .conversationId(conversationId)
                        .messageId(messageId)
                        .stepOrder(i + 1)
                        .stepType(s.stepType())
                        .label(truncate(s.label(), 120))
                        .detail(truncate(s.detail(), 255))
                        .build());
            }
            stepRepository.saveAll(entities);
            log.debug("Saved {} execution steps for messageId={}", entities.size(), messageId);
        } catch (Exception ex) {
            log.error("Failed to save execution steps for messageId={}: {}", messageId, ex.getMessage());
        }
    }

    public Map<Long, List<ExecutionStepDto>> getStepsByMessageIds(Collection<Long> messageIds) {
        if (messageIds == null || messageIds.isEmpty()) {
            return Map.of();
        }
        return stepRepository.findByMessageIdInOrderByMessageIdAscStepOrderAsc(messageIds)
                .stream()
                .collect(Collectors.groupingBy(
                        AiExecutionStep::getMessageId,
                        Collectors.mapping(
                                s -> new ExecutionStepDto(s.getStepOrder(), s.getStepType(), s.getLabel(), s.getDetail()),
                                Collectors.toList()
                        )
                ));
    }

    private String truncate(String value, int maxLen) {
        if (value == null) return null;
        return value.length() <= maxLen ? value : value.substring(0, maxLen);
    }
}