package com.example.knowledgechatbot.dto;

import java.time.Instant;
import java.util.List;

public record ConversationDetailResponse(
        String conversationId,
        String title,
        Instant createdAt,
        Instant updatedAt,
        String summary,
        List<MessageResponse> messages
) {
}
