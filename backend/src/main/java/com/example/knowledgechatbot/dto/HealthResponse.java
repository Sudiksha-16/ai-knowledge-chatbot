package com.example.knowledgechatbot.dto;

import java.time.Instant;

public record HealthResponse(
        String status,
        String service,
        String database,
        long knowledgeBaseChunks,
        Instant timestamp
) {
}
