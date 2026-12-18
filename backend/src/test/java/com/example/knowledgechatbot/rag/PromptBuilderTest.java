package com.example.knowledgechatbot.rag;

import com.example.knowledgechatbot.config.AiProperties;
import com.example.knowledgechatbot.entity.Message;
import com.example.knowledgechatbot.exception.TokenBudgetValidationException;
import com.example.knowledgechatbot.model.BuiltPrompt;
import com.example.knowledgechatbot.model.ExecutionMode;
import com.example.knowledgechatbot.model.MemoryContext;
import com.example.knowledgechatbot.model.MessageRole;
import com.example.knowledgechatbot.model.RetrievedChunk;
import com.example.knowledgechatbot.usage.TokenTrackingService;
import org.junit.jupiter.api.Test;

import java.time.Instant;
import java.util.List;
import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class PromptBuilderTest {

    @Test
    void enforcesMaxInputTokensByTrimmingContextAndHistory() {
        AiProperties properties = new AiProperties();
        properties.setMaxInputTokens(260);
        TokenTrackingService tokenTrackingService = new TokenTrackingService(properties);
        PromptBuilder promptBuilder = new PromptBuilder(tokenTrackingService, properties);

        List<RetrievedChunk> chunks = List.of(
                new RetrievedChunk("1", "Employee_Leave_Policy.txt", 0,
                        "Eligible employees receive 24 working days of annual leave per calendar year.",
                        15, 0.9, Map.of()),
                new RetrievedChunk("2", "Business_Travel_Policy.txt", 0,
                        "Domestic hotel reimbursement is limited to INR 6,000 per night excluding applicable taxes. ".repeat(10),
                        150, 0.7, Map.of())
        );

        Message oldMessage = new Message();
        oldMessage.setRole(MessageRole.USER);
        oldMessage.setContent("Previous question ".repeat(20));
        oldMessage.setTimestamp(Instant.now());

        MemoryContext memory = new MemoryContext("", 0, List.of(oldMessage), 45, 45);

        BuiltPrompt built = promptBuilder.buildPrompt("How many annual leave days?", chunks, memory, ExecutionMode.OPTIMIZED);

        assertThat(built.inputTokens()).isLessThanOrEqualTo(260);
        assertThat(built.sourceFilenames()).containsExactly("Employee_Leave_Policy.txt");
    }

    @Test
    void throwsValidationExceptionWhenQuestionItselfExceedsMaxInputTokens() {
        AiProperties properties = new AiProperties();
        properties.setMaxInputTokens(50);
        PromptBuilder promptBuilder = new PromptBuilder(new TokenTrackingService(properties), properties);

        assertThatThrownBy(() -> promptBuilder.buildPrompt(
                "Very long question ".repeat(30),
                List.of(),
                MemoryContext.empty(),
                ExecutionMode.OPTIMIZED
        )).isInstanceOf(TokenBudgetValidationException.class);
    }
}
