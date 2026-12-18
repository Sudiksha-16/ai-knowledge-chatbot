package com.example.knowledgechatbot.model;

import com.example.knowledgechatbot.entity.Message;

import java.util.List;

public record MemoryContext(
        String summary,
        int summaryTokens,
        List<Message> recentMessages,
        int recentMessagesTokens,
        int totalHistoryTokens
) {
    public static MemoryContext empty() {
        return new MemoryContext("", 0, List.of(), 0, 0);
    }
}
