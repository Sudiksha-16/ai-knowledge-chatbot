package com.example.knowledgechatbot.model;

import java.util.Map;

public record RetrievedChunk(
        String chunkId,
        String documentName,
        int chunkIndex,
        String content,
        int tokenCount,
        double similarityScore,
        Map<String, Object> metadata
) {
}
