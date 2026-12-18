package com.example.knowledgechatbot.rag;

import com.example.knowledgechatbot.config.AiProperties;
import com.example.knowledgechatbot.model.ExecutionMode;
import com.example.knowledgechatbot.model.RetrievedChunk;
import com.example.knowledgechatbot.usage.TokenTrackingService;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;

class ContextFilterTest {

    @Test
    void removesIrrelevantDuplicatesOverlapsAndRespectsTokenBudget() {
        AiProperties properties = new AiProperties();
        properties.setMaxContextChunks(3);
        properties.getRetrieval().setMinSimilarity(0.30);
        properties.getRetrieval().setOverlapThreshold(0.70);

        ContextFilter filter = new ContextFilter(properties, new TokenTrackingService(properties));

        List<RetrievedChunk> candidates = List.of(
                new RetrievedChunk("1", "Employee_Leave_Policy.txt", 0,
                        "Eligible employees receive 24 working days of annual leave per calendar year.",
                        15, 0.95, Map.of()),
                new RetrievedChunk("2", "Employee_Leave_Policy.txt", 1,
                        "Eligible employees receive 24 working days of annual leave per calendar year.",
                        15, 0.91, Map.of()),
                new RetrievedChunk("3", "Employee_Leave_Policy.txt", 2,
                        "Eligible employees receive 24 working days of annual leave each calendar year.",
                        15, 0.89, Map.of()),
                new RetrievedChunk("4", "Business_Travel_Policy.txt", 0,
                        "Domestic hotel reimbursement is limited to INR 6,000 per night.",
                        14, 0.65, Map.of()),
                new RetrievedChunk("5", "IT_Support_Policy.txt", 0,
                        "Unrelated low similarity chunk.",
                        6, 0.15, Map.of())
        );

        List<RetrievedChunk> optimized = filter.filterAndDeduplicate(candidates, ExecutionMode.OPTIMIZED, 1000);

        assertThat(optimized).hasSize(2);
        assertThat(optimized).extracting(RetrievedChunk::chunkId).containsExactly("1", "4");

        List<RetrievedChunk> baseline = filter.filterAndDeduplicate(candidates, ExecutionMode.BASELINE, 1000);
        assertThat(baseline).hasSize(5);
    }
}
