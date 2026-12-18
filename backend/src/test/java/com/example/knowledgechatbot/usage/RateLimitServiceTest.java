package com.example.knowledgechatbot.usage;

import com.example.knowledgechatbot.config.AiProperties;
import com.example.knowledgechatbot.exception.RateLimitExceededException;
import com.example.knowledgechatbot.model.ExecutionMode;
import com.example.knowledgechatbot.model.RequestStatus;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import static org.assertj.core.api.Assertions.assertThatCode;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.contains;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.verify;

@ExtendWith(MockitoExtension.class)
class RateLimitServiceTest {

    @Mock
    private UsageService usageService;

    @Test
    void allowsConfiguredCapacityAndBlocksExcessRequestsWith429Exception() {
        AiProperties properties = new AiProperties();
        properties.getRateLimit().setRequestsPerMinute(3);
        properties.getRateLimit().setRefillPeriodSeconds(60);

        RateLimitService rateLimitService = new RateLimitService(properties, usageService);

        for (int i = 0; i < 3; i++) {
            assertThatCode(() -> rateLimitService.checkRateLimit(
                    "ip:127.0.0.1", "demo-user", "conv-1", ExecutionMode.OPTIMIZED
            )).doesNotThrowAnyException();
        }

        assertThatThrownBy(() -> rateLimitService.checkRateLimit(
                "ip:127.0.0.1", "demo-user", "conv-1", ExecutionMode.OPTIMIZED
        )).isInstanceOf(RateLimitExceededException.class);

        verify(usageService).recordBlockedRequest(
                eq("demo-user"),
                eq("conv-1"),
                eq(ExecutionMode.OPTIMIZED),
                eq(RequestStatus.BLOCKED_RATE_LIMIT),
                contains("Rate limit exceeded")
        );
    }
}
