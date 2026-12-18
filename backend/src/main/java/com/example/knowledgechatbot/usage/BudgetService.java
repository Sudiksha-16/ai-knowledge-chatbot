package com.example.knowledgechatbot.usage;

import com.example.knowledgechatbot.config.AiProperties;
import com.example.knowledgechatbot.entity.DailyUsage;
import com.example.knowledgechatbot.exception.BudgetExceededException;
import com.example.knowledgechatbot.model.ExecutionMode;
import com.example.knowledgechatbot.model.RequestStatus;
import com.example.knowledgechatbot.repository.DailyUsageRepository;
import org.springframework.stereotype.Service;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.ZoneOffset;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.ConcurrentMap;
import java.util.concurrent.locks.ReentrantLock;

@Service
public class BudgetService {

    public static final String BUDGET_EXCEEDED_MESSAGE =
            "Your configured daily AI usage budget has been reached. Please try again after the daily reset.";

    private final DailyUsageRepository dailyUsageRepository;
    private final UsageService usageService;
    private final CostCalculationService costCalculationService;
    private final AiProperties aiProperties;
    private final ConcurrentMap<String, ReentrantLock> userLocks = new ConcurrentHashMap<>();

    public BudgetService(
            DailyUsageRepository dailyUsageRepository,
            UsageService usageService,
            CostCalculationService costCalculationService,
            AiProperties aiProperties
    ) {
        this.dailyUsageRepository = dailyUsageRepository;
        this.usageService = usageService;
        this.costCalculationService = costCalculationService;
        this.aiProperties = aiProperties;
    }

    public void validatePreflightBudget(
            String userId,
            int estimatedInputTokens,
            int maxOutputTokens,
            ExecutionMode mode,
            String conversationId
    ) {
        ReentrantLock lock = userLocks.computeIfAbsent(userId, key -> new ReentrantLock());
        lock.lock();
        try {
            LocalDate today = LocalDate.now(ZoneOffset.UTC);
            DailyUsage daily = getOrCreateDailyUsage(userId, today);

            long maxDailyTokens = aiProperties.getBudget().getMaxDailyTokensPerUser();
            BigDecimal maxDailyCost = aiProperties.getBudget().getMaxDailyCostPerUser();

            long estimatedRequestTokens = (long) Math.max(0, estimatedInputTokens) + Math.max(0, maxOutputTokens);
            BigDecimal estimatedRequestCost = costCalculationService.calculateTotalChatCost(
                    estimatedInputTokens, maxOutputTokens
            );

            if (daily.getTotalTokens() >= maxDailyTokens
                    || (daily.getTotalTokens() + estimatedRequestTokens) > maxDailyTokens) {
                usageService.recordBlockedRequest(
                        userId,
                        conversationId,
                        mode,
                        RequestStatus.BLOCKED_BUDGET,
                        "Daily token budget exceeded: used=" + daily.getTotalTokens()
                                + ", estimatedNext=" + estimatedRequestTokens
                                + ", limit=" + maxDailyTokens
                );
                throw new BudgetExceededException(BUDGET_EXCEEDED_MESSAGE);
            }

            BigDecimal currentCost = daily.getEstimatedCost() != null ? daily.getEstimatedCost() : BigDecimal.ZERO;
            if (maxDailyCost != null && (currentCost.compareTo(maxDailyCost) >= 0
                    || currentCost.add(estimatedRequestCost).compareTo(maxDailyCost) > 0)) {
                usageService.recordBlockedRequest(
                        userId,
                        conversationId,
                        mode,
                        RequestStatus.BLOCKED_BUDGET,
                        "Daily cost budget exceeded: used=" + currentCost
                                + ", estimatedNext=" + estimatedRequestCost
                                + ", limit=" + maxDailyCost
                );
                throw new BudgetExceededException(BUDGET_EXCEEDED_MESSAGE);
            }
        } finally {
            lock.unlock();
        }
    }

    public void recordActualDailyUsage(
            String userId,
            int inputTokens,
            int outputTokens,
            int totalTokens,
            BigDecimal estimatedCost
    ) {
        ReentrantLock lock = userLocks.computeIfAbsent(userId, key -> new ReentrantLock());
        lock.lock();
        try {
            LocalDate today = LocalDate.now(ZoneOffset.UTC);
            DailyUsage daily = getOrCreateDailyUsage(userId, today);

            daily.setTotalRequests(daily.getTotalRequests() + 1);
            daily.setInputTokens(daily.getInputTokens() + inputTokens);
            daily.setOutputTokens(daily.getOutputTokens() + outputTokens);
            daily.setTotalTokens(daily.getTotalTokens() + totalTokens);

            BigDecimal currentCost = daily.getEstimatedCost() != null ? daily.getEstimatedCost() : BigDecimal.ZERO;
            BigDecimal addedCost = estimatedCost != null ? estimatedCost : BigDecimal.ZERO;
            daily.setEstimatedCost(currentCost.add(addedCost));

            dailyUsageRepository.save(daily);
        } finally {
            lock.unlock();
        }
    }

    private DailyUsage getOrCreateDailyUsage(String userId, LocalDate date) {
        return dailyUsageRepository.findByUserIdAndUsageDate(userId, date)
                .orElseGet(() -> {
                    DailyUsage created = new DailyUsage();
                    created.setId(UUID.randomUUID().toString());
                    created.setUserId(userId);
                    created.setUsageDate(date);
                    created.setTotalRequests(0);
                    created.setInputTokens(0L);
                    created.setOutputTokens(0L);
                    created.setTotalTokens(0L);
                    created.setEstimatedCost(BigDecimal.ZERO);
                    return dailyUsageRepository.save(created);
                });
    }
}
