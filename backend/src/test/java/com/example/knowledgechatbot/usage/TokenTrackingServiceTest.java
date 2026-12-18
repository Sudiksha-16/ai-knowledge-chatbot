package com.example.knowledgechatbot.usage;

import com.example.knowledgechatbot.config.AiProperties;
import com.example.knowledgechatbot.model.BuiltPrompt;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

class TokenTrackingServiceTest {

    @Test
    void countsTokensAndTruncatesSafelyWithinLimit() {
        AiProperties properties = new AiProperties();
        TokenTrackingService service = new TokenTrackingService(properties);

        int count = service.countTokens("Eligible employees receive 24 working days of annual leave.");
        assertThat(count).isGreaterThan(5);

        int messageTokens = service.countPromptMessagesTokens(List.of(
                new BuiltPrompt.PromptMessage("system", "You are a policy assistant."),
                new BuiltPrompt.PromptMessage("user", "How many leave days?")
        ));
        assertThat(messageTokens).isGreaterThan(10);

        String longText = "Annual leave policy statement. ".repeat(40);
        String truncated = service.truncateToTokenLimit(longText, 25);
        assertThat(service.countTokens(truncated)).isLessThanOrEqualTo(25);
        assertThat(truncated).isNotBlank();
    }
}
