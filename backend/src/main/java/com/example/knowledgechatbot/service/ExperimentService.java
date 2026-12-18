package com.example.knowledgechatbot.service;

import com.example.knowledgechatbot.dto.ChatRequest;
import com.example.knowledgechatbot.dto.ChatResponse;
import com.example.knowledgechatbot.dto.ExperimentResponse;
import com.example.knowledgechatbot.model.ExecutionMode;
import com.example.knowledgechatbot.usage.CostCalculationService;
import org.springframework.stereotype.Service;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.ArrayList;
import java.util.List;

@Service
public class ExperimentService {

    private static final List<String> BENCHMARK_QUESTIONS = List.of(
            "How many annual leave days do employees receive?",
            "How many annual leave days can be carried forward?",
            "How many days can employees work from home?",
            "What is the domestic hotel reimbursement limit?",
            "How quickly are standard IT tickets acknowledged?"
    );

    private final ChatService chatService;
    private final ConversationService conversationService;
    private final CostCalculationService costCalculationService;

    public ExperimentService(
            ChatService chatService,
            ConversationService conversationService,
            CostCalculationService costCalculationService
    ) {
        this.chatService = chatService;
        this.conversationService = conversationService;
        this.costCalculationService = costCalculationService;
    }

    public ExperimentResponse runComparison(String userId, String rateLimitKey) {
        List<ChatResponse> baselineResults = runSuite(userId, rateLimitKey, ExecutionMode.BASELINE);
        List<ChatResponse> optimizedResults = runSuite(userId, rateLimitKey, ExecutionMode.OPTIMIZED);

        ExperimentResponse.ModeMetrics baseline = aggregate(baselineResults);
        ExperimentResponse.ModeMetrics optimized = aggregate(optimizedResults);

        return new ExperimentResponse(
                baseline,
                optimized,
                reductionPercent(baseline.averageInputTokens(), optimized.averageInputTokens()),
                reductionPercent(baseline.averageOutputTokens(), optimized.averageOutputTokens()),
                reductionPercent(baseline.averageTotalTokens(), optimized.averageTotalTokens()),
                reductionPercent(
                        baseline.averageCostPerRequest().doubleValue(),
                        optimized.averageCostPerRequest().doubleValue()
                ),
                costCalculationService.getCurrency(),
                BENCHMARK_QUESTIONS.size()
        );
    }

    private List<ChatResponse> runSuite(String userId, String rateLimitKey, ExecutionMode mode) {
        String conversationId = conversationService.createConversation(userId).conversationId();
        List<ChatResponse> responses = new ArrayList<>();
        try {
            for (String question : BENCHMARK_QUESTIONS) {
                responses.add(chatService.processChat(
                        new ChatRequest(userId, conversationId, question, mode),
                        userId,
                        rateLimitKey
                ));
            }
        } finally {
            conversationService.deleteConversation(conversationId, userId);
        }
        return responses;
    }

    private ExperimentResponse.ModeMetrics aggregate(List<ChatResponse> results) {
        int count = results.size();
        if (count == 0) {
            return new ExperimentResponse.ModeMetrics(0, 0, 0, BigDecimal.ZERO);
        }
        double totalInput = 0;
        double totalOutput = 0;
        double totalTokens = 0;
        BigDecimal totalCost = BigDecimal.ZERO;

        for (ChatResponse response : results) {
            totalInput += response.usage().inputTokens();
            totalOutput += response.usage().outputTokens();
            totalTokens += response.usage().totalTokens();
            if (response.usage().estimatedCost() != null) {
                totalCost = totalCost.add(response.usage().estimatedCost());
            }
        }

        return new ExperimentResponse.ModeMetrics(
                round2(totalInput / count),
                round2(totalOutput / count),
                round2(totalTokens / count),
                totalCost.divide(BigDecimal.valueOf(count), 8, RoundingMode.HALF_UP)
        );
    }

    private double reductionPercent(double baseline, double optimized) {
        if (baseline <= 0.0) {
            return 0.0;
        }
        return round2(((baseline - optimized) / baseline) * 100.0);
    }

    private double round2(double val) {
        return Math.round(val * 100.0) / 100.0;
    }
}
