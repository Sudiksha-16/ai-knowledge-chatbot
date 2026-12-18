package com.example.knowledgechatbot.dto;

import java.math.BigDecimal;

public record ExperimentResponse(
        ModeMetrics baseline,
        ModeMetrics optimized,
        double inputTokenReductionPercent,
        double outputTokenReductionPercent,
        double totalTokenReductionPercent,
        double costReductionPercent,
        String currency,
        int questionsEvaluated
) {
    public record ModeMetrics(
            double averageInputTokens,
            double averageOutputTokens,
            double averageTotalTokens,
            BigDecimal averageCostPerRequest
    ) {
    }
}
