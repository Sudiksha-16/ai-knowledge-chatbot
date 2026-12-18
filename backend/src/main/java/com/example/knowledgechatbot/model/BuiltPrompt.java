package com.example.knowledgechatbot.model;

import java.util.List;

public record BuiltPrompt(
        List<PromptMessage> messages,
        List<String> sourceFilenames,
        int inputTokens,
        int contextTokens,
        int historyTokens
) {
    public record PromptMessage(String role, String content) {
    }
}
