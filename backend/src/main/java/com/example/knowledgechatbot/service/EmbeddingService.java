package com.example.knowledgechatbot.service;

import java.util.List;

public interface EmbeddingService {

    EmbeddingResult generateEmbedding(String text);

    record EmbeddingResult(List<Double> vector, int tokensUsed) {
    }
}
