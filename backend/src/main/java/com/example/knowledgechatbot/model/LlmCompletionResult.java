package com.example.knowledgechatbot.model;

public record LlmCompletionResult(
        String content,
        int promptTokens,
        int completionTokens,
        int totalTokens,
        boolean providerReportedUsage
) {
}
