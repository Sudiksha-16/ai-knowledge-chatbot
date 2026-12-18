package com.example.knowledgechatbot.usage;

import com.example.knowledgechatbot.config.AiProperties;
import com.example.knowledgechatbot.exception.RateLimitExceededException;
import com.example.knowledgechatbot.model.ExecutionMode;
import com.example.knowledgechatbot.model.RequestStatus;
import io.github.bucket4j.Bandwidth;
import io.github.bucket4j.Bucket;
import io.github.bucket4j.ConsumptionProbe;
import org.springframework.stereotype.Service;

import java.time.Duration;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.ConcurrentMap;
import java.util.concurrent.TimeUnit;

@Service
public class RateLimitService {

    private final AiProperties aiProperties;
    private final UsageService usageService;
    private final ConcurrentMap<String, Bucket> buckets = new ConcurrentHashMap<>();

    public RateLimitService(AiProperties aiProperties, UsageService usageService) {
        this.aiProperties = aiProperties;
        this.usageService = usageService;
    }

    public void checkRateLimit(String rateLimitKey, String userId, String conversationId, ExecutionMode mode) {
        Bucket bucket = buckets.computeIfAbsent(rateLimitKey, key -> createBucket());
        ConsumptionProbe probe = bucket.tryConsumeAndReturnRemaining(1);
        if (!probe.isConsumed()) {
            long retryAfterSeconds = Math.max(1L, TimeUnit.NANOSECONDS.toSeconds(probe.getNanosToWaitForRefill()) + 1L);
            usageService.recordBlockedRequest(
                    userId,
                    conversationId,
                    mode,
                    RequestStatus.BLOCKED_RATE_LIMIT,
                    "Rate limit exceeded for key=" + rateLimitKey
            );
            throw new RateLimitExceededException(
                    "Rate limit exceeded. Maximum " + aiProperties.getRateLimit().getRequestsPerMinute()
                            + " requests per minute allowed. Please retry in " + retryAfterSeconds + " seconds.",
                    retryAfterSeconds
            );
        }
    }

    public void resetBuckets() {
        buckets.clear();
    }

    private Bucket createBucket() {
        int capacity = Math.max(1, aiProperties.getRateLimit().getRequestsPerMinute());
        int refillSeconds = Math.max(1, aiProperties.getRateLimit().getRefillPeriodSeconds());
        Bandwidth bandwidth = Bandwidth.builder()
                .capacity(capacity)
                .refillGreedy(capacity, Duration.ofSeconds(refillSeconds))
                .build();
        return Bucket.builder()
                .addLimit(bandwidth)
                .build();
    }
}
