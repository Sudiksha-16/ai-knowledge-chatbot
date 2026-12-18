package com.example.knowledgechatbot.usage;

import com.example.knowledgechatbot.config.AiProperties;
import com.example.knowledgechatbot.entity.DailyUsage;
import com.example.knowledgechatbot.exception.BudgetExceededException;
import com.example.knowledgechatbot.model.ExecutionMode;
import com.example.knowledgechatbot.model.RequestStatus;
import com.example.knowledgechatbot.repository.DailyUsageRepository;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThatCode;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.contains;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class BudgetServiceTest {

    @Mock
    private DailyUsageRepository dailyUsageRepository;
    @Mock
    private UsageService usageService;

    @Test
    void blocksWhenDailyTokenOrCostBudgetWouldBeExceededAndRecordsBlockedAttempt() {
        AiProperties properties = new AiProperties();
        properties.getBudget().setMaxDailyTokensPerUser(1000);
        properties.getBudget().setMaxDailyCostPerUser(new BigDecimal("0.05"));
        properties.getPricing().setInputCostPer1kTokens(new BigDecimal("0.01"));
        properties.getPricing().setOutputCostPer1kTokens(new BigDecimal("0.02"));

        CostCalculationService costService = new CostCalculationService(properties);
        BudgetService budgetService = new BudgetService(dailyUsageRepository, usageService, costService, properties);

        DailyUsage existing = new DailyUsage();
        existing.setUserId("demo-user");
        existing.setUsageDate(LocalDate.now());
        existing.setTotalTokens(800);
        existing.setEstimatedCost(new BigDecimal("0.01"));

        when(dailyUsageRepository.findByUserIdAndUsageDate(eq("demo-user"), any(LocalDate.class)))
                .thenReturn(Optional.of(existing));

        assertThatCode(() -> budgetService.validatePreflightBudget(
                "demo-user", 100, 50, ExecutionMode.OPTIMIZED, "conv-1"
        )).doesNotThrowAnyException();

        assertThatThrownBy(() -> budgetService.validatePreflightBudget(
                "demo-user", 200, 100, ExecutionMode.OPTIMIZED, "conv-1"
        )).isInstanceOf(BudgetExceededException.class)
                .hasMessageContaining("daily AI usage budget");

        verify(usageService).recordBlockedRequest(
                eq("demo-user"),
                eq("conv-1"),
                eq(ExecutionMode.OPTIMIZED),
                eq(RequestStatus.BLOCKED_BUDGET),
                contains("Daily token budget exceeded")
        );
    }

    @Test
    void blocksWhenDailyCostBudgetExceededEvenWithinTokenLimit() {
        AiProperties properties = new AiProperties();
        properties.getBudget().setMaxDailyTokensPerUser(100000);
        properties.getBudget().setMaxDailyCostPerUser(new BigDecimal("0.05"));
        properties.getPricing().setInputCostPer1kTokens(new BigDecimal("0.10"));
        properties.getPricing().setOutputCostPer1kTokens(new BigDecimal("0.10"));

        CostCalculationService costService = new CostCalculationService(properties);
        BudgetService budgetService = new BudgetService(dailyUsageRepository, usageService, costService, properties);

        DailyUsage existing = new DailyUsage();
        existing.setUserId("demo-user");
        existing.setUsageDate(LocalDate.now());
        existing.setTotalTokens(400);
        existing.setEstimatedCost(new BigDecimal("0.045"));

        when(dailyUsageRepository.findByUserIdAndUsageDate(eq("demo-user"), any(LocalDate.class)))
                .thenReturn(Optional.of(existing));

        assertThatThrownBy(() -> budgetService.validatePreflightBudget(
                "demo-user", 100, 100, ExecutionMode.OPTIMIZED, "conv-1"
        )).isInstanceOf(BudgetExceededException.class);

        verify(usageService).recordBlockedRequest(
                eq("demo-user"),
                eq("conv-1"),
                eq(ExecutionMode.OPTIMIZED),
                eq(RequestStatus.BLOCKED_BUDGET),
                contains("Daily cost budget exceeded")
        );
    }
}
