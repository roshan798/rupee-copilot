package com.roshan798.rupee_copilot.service;

import com.roshan798.rupee_copilot.dto.copilot.AiUsageSummaryResponse;
import com.roshan798.rupee_copilot.repository.AiUsageLogRepository;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class AiUsageServiceTest {

    @Mock
    private AiUsageLogRepository aiUsageLogRepository;

    @InjectMocks
    private AiUsageService aiUsageService;

    @Test
    void summarizesUsageAndClampsDaysToMaximum() {
        Long userId = 42L;
        when(aiUsageLogRepository.sumTotalTokensByUserSince(eq(userId), any(Instant.class))).thenReturn(250L);
        when(aiUsageLogRepository.summarizeUsageByAgentAndModel(eq(userId), any(Instant.class)))
                .thenReturn(List.<Object[]>of(new Object[]{"ANALYTICS", "gemini-flash", 100L, 150L, 250L}));

        AiUsageSummaryResponse response = aiUsageService.getUserUsageSummary(userId, 500);

        assertEquals(365, response.days());
        assertEquals(250L, response.totalTokens());
        assertEquals(1, response.breakdown().size());
        assertEquals("ANALYTICS", response.breakdown().getFirst().agentName());
        assertEquals(100L, response.breakdown().getFirst().promptTokens());
        assertEquals(150L, response.breakdown().getFirst().completionTokens());
        verify(aiUsageLogRepository).sumTotalTokensByUserSince(userId, response.since());
        verify(aiUsageLogRepository).summarizeUsageByAgentAndModel(userId, response.since());
        assertTrue(response.since().isAfter(Instant.now().minus(366, ChronoUnit.DAYS)));
        assertTrue(response.since().isBefore(Instant.now().minus(364, ChronoUnit.DAYS)));
    }

    @Test
    void clampsDaysToMinimumOfOne() {
        Long userId = 42L;
        when(aiUsageLogRepository.sumTotalTokensByUserSince(eq(userId), any(Instant.class))).thenReturn(0L);
        when(aiUsageLogRepository.summarizeUsageByAgentAndModel(eq(userId), any(Instant.class))).thenReturn(List.of());

        AiUsageSummaryResponse response = aiUsageService.getUserUsageSummary(userId, 0);

        assertEquals(1, response.days());
        assertTrue(response.since().isAfter(Instant.now().minus(2, ChronoUnit.DAYS)));
        assertTrue(response.since().isBefore(Instant.now()));
    }
}
