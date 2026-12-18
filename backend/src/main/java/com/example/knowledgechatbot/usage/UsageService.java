package com.example.knowledgechatbot.usage;

import com.example.knowledgechatbot.config.AiProperties;
import com.example.knowledgechatbot.dto.UsageResponse;
import com.example.knowledgechatbot.entity.DailyUsage;
import com.example.knowledgechatbot.entity.UsageRecord;
import com.example.knowledgechatbot.model.ExecutionMode;
import com.example.knowledgechatbot.model.RequestStatus;
import com.example.knowledgechatbot.repository.DailyUsageRepository;
import com.example.knowledgechatbot.repository.UsageRepository;
import org.springframework.stereotype.Service;

import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneOffset;
import java.util.List;
import java.util.UUID;

@Service
public class UsageService {

    private final UsageRepository usageRepository;
    private final DailyUsageRepository dailyUsageRepository;
    private final CostCalculationService costCalculationService;
    private final AiProperties aiProperties;

    public UsageService(
            UsageRepository usageRepository,
            DailyUsageRepository dailyUsageRepository,
            CostCalculationService costCalculationService,
            AiProperties aiProperties
    ) {
        this.usageRepository = usageRepository;
        this.dailyUsageRepository = dailyUsageRepository;
        this.costCalculationService = costCalculationService;
        this.aiProperties = aiProperties;
    }

    public UsageRecord recordSuccessfulUsage(
            String userId,
            String conversationId,
            int inputTokens,
            int contextTokens,
            int historyTokens,
            int outputTokens,
            int totalTokens,
            BigDecimal estimatedCost,
            ExecutionMode mode
    ) {
        UsageRecord record = new UsageRecord();
        record.setId(UUID.randomUUID().toString());
        record.setUserId(userId);
        record.setConversationId(conversationId);
        record.setInputTokens(inputTokens);
        record.setContextTokens(contextTokens);
        record.setHistoryTokens(historyTokens);
        record.setOutputTokens(outputTokens);
        record.setTotalTokens(totalTokens);
        record.setEstimatedCost(estimatedCost);
        record.setCurrency(costCalculationService.getCurrency());
        record.setExecutionMode(mode != null ? mode : ExecutionMode.OPTIMIZED);
        record.setRequestStatus(RequestStatus.SUCCESS);
        record.setBlockReason(null);
        record.setUsageDate(LocalDate.now(ZoneOffset.UTC));
        record.setTimestamp(Instant.now());
        return usageRepository.save(record);
    }

    public UsageRecord recordBlockedRequest(
            String userId,
            String conversationId,
            ExecutionMode mode,
            RequestStatus status,
            String blockReason
    ) {
        UsageRecord record = new UsageRecord();
        record.setId(UUID.randomUUID().toString());
        record.setUserId(userId);
        record.setConversationId(conversationId);
        record.setInputTokens(0);
        record.setContextTokens(0);
        record.setHistoryTokens(0);
        record.setOutputTokens(0);
        record.setTotalTokens(0);
        record.setEstimatedCost(BigDecimal.ZERO);
        record.setCurrency(costCalculationService.getCurrency());
        record.setExecutionMode(mode != null ? mode : ExecutionMode.OPTIMIZED);
        record.setRequestStatus(status);
        record.setBlockReason(blockReason);
        record.setUsageDate(LocalDate.now(ZoneOffset.UTC));
        record.setTimestamp(Instant.now());
        return usageRepository.save(record);
    }

    public UsageResponse getUsageSummary(String userId) {
        List<UsageRecord> records = usageRepository.findByUserId(userId);

        long successfulRequests = 0;
        long blockedRequests = 0;
        long inputTokens = 0;
        long contextTokens = 0;
        long historyTokens = 0;
        long outputTokens = 0;
        long totalTokens = 0;
        BigDecimal totalCost = BigDecimal.ZERO;

        for (UsageRecord record : records) {
            if (record.getRequestStatus() == RequestStatus.SUCCESS) {
                successfulRequests++;
                inputTokens += record.getInputTokens();
                contextTokens += record.getContextTokens();
                historyTokens += record.getHistoryTokens();
                outputTokens += record.getOutputTokens();
                totalTokens += record.getTotalTokens();
                if (record.getEstimatedCost() != null) {
                    totalCost = totalCost.add(record.getEstimatedCost());
                }
            } else if (record.getRequestStatus() == RequestStatus.BLOCKED_BUDGET
                    || record.getRequestStatus() == RequestStatus.BLOCKED_RATE_LIMIT) {
                blockedRequests++;
            }
        }

        LocalDate today = LocalDate.now(ZoneOffset.UTC);
        DailyUsage daily = dailyUsageRepository.findByUserIdAndUsageDate(userId, today).orElse(null);

        long dailyTokensUsed = daily != null ? daily.getTotalTokens() : 0L;
        BigDecimal dailyCostUsed = daily != null && daily.getEstimatedCost() != null
                ? daily.getEstimatedCost()
                : BigDecimal.ZERO;

        return new UsageResponse(
                successfulRequests,
                blockedRequests,
                inputTokens,
                contextTokens,
                historyTokens,
                outputTokens,
                totalTokens,
                totalCost,
                costCalculationService.getCurrency(),
                dailyTokensUsed,
                aiProperties.getBudget().getMaxDailyTokensPerUser(),
                dailyCostUsed,
                aiProperties.getBudget().getMaxDailyCostPerUser()
        );
    }
}
