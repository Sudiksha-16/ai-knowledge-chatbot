package com.example.knowledgechatbot.dto;

import java.time.Instant;

public record ConversationResponse(
        String conversationId,
        String title,
        Instant createdAt,
        Instant updatedAt
) {
}
