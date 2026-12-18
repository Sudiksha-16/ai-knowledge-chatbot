package com.example.knowledgechatbot.dto;

import java.math.BigDecimal;

public record UsageResponse(
        long requests,
        long blockedRequests,
        long inputTokens,
        long contextTokens,
        long historyTokens,
        long outputTokens,
        long totalTokens,
        BigDecimal estimatedCost,
        String currency,
        long dailyTokensUsed,
        long dailyTokenLimit,
        BigDecimal dailyCostUsed,
        BigDecimal dailyCostLimit
) {
}
