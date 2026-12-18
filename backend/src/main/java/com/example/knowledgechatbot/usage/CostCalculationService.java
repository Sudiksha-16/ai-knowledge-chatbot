package com.example.knowledgechatbot.usage;

import com.example.knowledgechatbot.config.AiProperties;
import org.springframework.stereotype.Service;

import java.math.BigDecimal;
import java.math.RoundingMode;

@Service
public class CostCalculationService {

    private static final BigDecimal ONE_THOUSAND = BigDecimal.valueOf(1000L);
    private static final int COST_SCALE = 8;

    private final AiProperties aiProperties;

    public CostCalculationService(AiProperties aiProperties) {
        this.aiProperties = aiProperties;
    }

    public BigDecimal calculateInputCost(int inputTokens) {
        return calculateCost(inputTokens, aiProperties.getPricing().getInputCostPer1kTokens());
    }

    public BigDecimal calculateOutputCost(int outputTokens) {
        return calculateCost(outputTokens, aiProperties.getPricing().getOutputCostPer1kTokens());
    }

    public BigDecimal calculateTotalChatCost(int inputTokens, int outputTokens) {
        return calculateInputCost(inputTokens)
                .add(calculateOutputCost(outputTokens))
                .setScale(COST_SCALE, RoundingMode.HALF_UP);
    }

    public BigDecimal calculateEmbeddingCost(int embeddingTokens) {
        return calculateCost(embeddingTokens, aiProperties.getPricing().getEmbeddingCostPer1kTokens());
    }

    public String getCurrency() {
        String currency = aiProperties.getPricing().getCurrency();
        return (currency == null || currency.isBlank()) ? "INR" : currency.trim();
    }

    private BigDecimal calculateCost(int tokens, BigDecimal ratePer1k) {
        if (tokens <= 0 || ratePer1k == null) {
            return BigDecimal.ZERO.setScale(COST_SCALE, RoundingMode.HALF_UP);
        }
        return BigDecimal.valueOf(tokens)
                .divide(ONE_THOUSAND, 10, RoundingMode.HALF_UP)
                .multiply(ratePer1k)
                .setScale(COST_SCALE, RoundingMode.HALF_UP);
    }
}
