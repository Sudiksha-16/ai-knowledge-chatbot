package com.example.knowledgechatbot.dto;

import java.math.BigDecimal;

public record UsageSummaryDto(
        int inputTokens,
        int contextTokens,
        int historyTokens,
        int outputTokens,
        int totalTokens,
        BigDecimal estimatedCost,
        String currency,
        boolean estimated
) {
}
