package com.example.knowledgechatbot.dto;

import java.math.BigDecimal;
import java.util.List;

public record IngestionResponse(
        int documentsProcessed,
        int documentsSkipped,
        int chunksGenerated,
        int embeddingsStored,
        int embeddingTokens,
        BigDecimal estimatedEmbeddingCost,
        String currency,
        List<String> errors
) {
}
