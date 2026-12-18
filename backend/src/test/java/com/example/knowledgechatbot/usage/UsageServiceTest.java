package com.example.knowledgechatbot.usage;

import com.example.knowledgechatbot.config.AiProperties;
import com.example.knowledgechatbot.dto.UsageResponse;
import com.example.knowledgechatbot.entity.DailyUsage;
import com.example.knowledgechatbot.entity.UsageRecord;
import com.example.knowledgechatbot.model.ExecutionMode;
import com.example.knowledgechatbot.model.RequestStatus;
import com.example.knowledgechatbot.repository.DailyUsageRepository;
import com.example.knowledgechatbot.repository.UsageRepository;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class UsageServiceTest {

    @Mock
    private UsageRepository usageRepository;
    @Mock
    private DailyUsageRepository dailyUsageRepository;

    @Test
    void aggregatesSuccessfulAndBlockedRequestsWithDailyTotals() {
        AiProperties properties = new AiProperties();
        properties.getPricing().setCurrency("INR");
        properties.getBudget().setMaxDailyTokensPerUser(10000);
        properties.getBudget().setMaxDailyCostPerUser(new BigDecimal("0.10"));

        CostCalculationService costService = new CostCalculationService(properties);
        UsageService usageService = new UsageService(usageRepository, dailyUsageRepository, costService, properties);

        UsageRecord r1 = new UsageRecord();
        r1.setRequestStatus(RequestStatus.SUCCESS);
        r1.setExecutionMode(ExecutionMode.OPTIMIZED);
        r1.setInputTokens(500);
        r1.setContextTokens(200);
        r1.setHistoryTokens(50);
        r1.setOutputTokens(100);
        r1.setTotalTokens(600);
        r1.setEstimatedCost(new BigDecimal("0.012"));

        UsageRecord r2 = new UsageRecord();
        r2.setRequestStatus(RequestStatus.BLOCKED_RATE_LIMIT);

        DailyUsage daily = new DailyUsage();
        daily.setTotalTokens(600);
        daily.setEstimatedCost(new BigDecimal("0.012"));

        when(usageRepository.findByUserId("demo-user")).thenReturn(List.of(r1, r2));
        when(dailyUsageRepository.findByUserIdAndUsageDate(eq("demo-user"), any(LocalDate.class)))
                .thenReturn(Optional.of(daily));

        UsageResponse summary = usageService.getUsageSummary("demo-user");

        assertThat(summary.requests()).isEqualTo(1);
        assertThat(summary.blockedRequests()).isEqualTo(1);
        assertThat(summary.inputTokens()).isEqualTo(500);
        assertThat(summary.contextTokens()).isEqualTo(200);
        assertThat(summary.historyTokens()).isEqualTo(50);
        assertThat(summary.outputTokens()).isEqualTo(100);
        assertThat(summary.totalTokens()).isEqualTo(600);
        assertThat(summary.estimatedCost()).isEqualByComparingTo("0.012");
        assertThat(summary.dailyTokensUsed()).isEqualTo(600);
    }
}
