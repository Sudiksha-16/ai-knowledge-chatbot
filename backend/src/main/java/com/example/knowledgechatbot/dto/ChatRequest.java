package com.example.knowledgechatbot.dto;

import com.example.knowledgechatbot.model.ExecutionMode;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public record ChatRequest(
        @Size(max = 128, message = "userId must not exceed 128 characters")
        String userId,

        String conversationId,

        @NotBlank(message = "Message must not be blank")
        @Size(max = 16000, message = "Message exceeds allowed maximum length")
        String message,

        ExecutionMode mode
) {
}
