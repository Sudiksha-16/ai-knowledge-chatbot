package com.example.knowledgechatbot.dto;

import com.example.knowledgechatbot.model.MessageRole;

import java.time.Instant;
import java.util.List;

public record MessageResponse(
        String messageId,
        MessageRole role,
        String content,
        List<String> sources,
        Instant timestamp,
        UsageSummaryDto tokenUsage
) {
}
