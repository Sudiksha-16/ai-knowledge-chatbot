package com.example.knowledgechatbot.dto;

import com.example.knowledgechatbot.model.ExecutionMode;

import java.util.List;

public record ChatResponse(
        String conversationId,
        String answer,
        List<String> sources,
        ExecutionMode mode,
        UsageSummaryDto usage
) {
}
