package com.example.knowledgechatbot.usage;

import com.example.knowledgechatbot.config.AiProperties;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;

import static org.assertj.core.api.Assertions.assertThat;

class CostCalculationServiceTest {

    @Test
    void calculatesInputOutputAndEmbeddingCostsFromConfiguredRates() {
        AiProperties properties = new AiProperties();
        properties.getPricing().setInputCostPer1kTokens(new BigDecimal("0.015"));
        properties.getPricing().setOutputCostPer1kTokens(new BigDecimal("0.060"));
        properties.getPricing().setEmbeddingCostPer1kTokens(new BigDecimal("0.002"));
        properties.getPricing().setCurrency("INR");

        CostCalculationService service = new CostCalculationService(properties);

        BigDecimal chatCost = service.calculateTotalChatCost(1000, 500);
        // (1000/1000)*0.015 + (500/1000)*0.060 = 0.015 + 0.030 = 0.045
        assertThat(chatCost).isEqualByComparingTo("0.045");
        assertThat(service.calculateEmbeddingCost(500)).isEqualByComparingTo("0.001");
        assertThat(service.getCurrency()).isEqualTo("INR");
    }
}
