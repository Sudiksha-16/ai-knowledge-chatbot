package com.example.knowledgechatbot.rag;

import com.example.knowledgechatbot.config.AiProperties;
import com.example.knowledgechatbot.model.ExecutionMode;
import com.example.knowledgechatbot.model.RetrievedChunk;
import com.example.knowledgechatbot.usage.TokenTrackingService;
import org.springframework.stereotype.Component;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.Comparator;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Set;

@Component
public class ContextFilter {

    private final AiProperties aiProperties;
    private final TokenTrackingService tokenTrackingService;

    public ContextFilter(AiProperties aiProperties, TokenTrackingService tokenTrackingService) {
        this.aiProperties = aiProperties;
        this.tokenTrackingService = tokenTrackingService;
    }

    public List<RetrievedChunk> filterAndDeduplicate(
            List<RetrievedChunk> candidates,
            ExecutionMode mode,
            int availableContextTokenBudget
    ) {
        if (candidates == null || candidates.isEmpty() || availableContextTokenBudget <= 0) {
            return List.of();
        }

        boolean baseline = mode == ExecutionMode.BASELINE;
        int maxChunks = baseline
                ? aiProperties.getBaseline().getMaxContextChunks()
                : aiProperties.getMaxContextChunks();
        boolean deduplicate = !baseline || aiProperties.getBaseline().isDeduplicationEnabled();
        double minSimilarity = baseline ? 0.0 : aiProperties.getRetrieval().getMinSimilarity();
        double overlapThreshold = aiProperties.getRetrieval().getOverlapThreshold();

        List<RetrievedChunk> sorted = candidates.stream()
                .filter(chunk -> chunk.content() != null && !chunk.content().isBlank())
                .filter(chunk -> chunk.similarityScore() >= minSimilarity)
                .sorted(Comparator.comparingDouble(RetrievedChunk::similarityScore).reversed())
                .toList();

        List<RetrievedChunk> selected = new ArrayList<>();
        Set<String> seenExact = new HashSet<>();
        List<Set<String>> selectedTokenSets = new ArrayList<>();
        int usedTokens = 0;

        for (RetrievedChunk chunk : sorted) {
            if (selected.size() >= maxChunks) {
                break;
            }

            if (deduplicate) {
                String normalized = normalizeText(chunk.content());
                if (!seenExact.add(normalized)) {
                    continue;
                }
                Set<String> candidateTokens = tokenizeWords(normalized);
                if (isHighlyOverlapping(candidateTokens, selectedTokenSets, overlapThreshold)) {
                    continue;
                }
                selectedTokenSets.add(candidateTokens);
            }

            int chunkTokens = chunk.tokenCount() > 0
                    ? chunk.tokenCount()
                    : tokenTrackingService.countTokens(chunk.content());
            int formattedChunkTokens = chunkTokens + 10; // includes "[Source: filename]" header overhead

            if (usedTokens + formattedChunkTokens > availableContextTokenBudget) {
                continue;
            }

            selected.add(chunk);
            usedTokens += formattedChunkTokens;
        }

        return selected;
    }

    private boolean isHighlyOverlapping(
            Set<String> candidateTokens,
            List<Set<String>> existingSets,
            double threshold
    ) {
        if (candidateTokens.isEmpty()) {
            return false;
        }
        for (Set<String> existing : existingSets) {
            double similarity = jaccardSimilarity(candidateTokens, existing);
            if (similarity >= threshold) {
                return true;
            }
        }
        return false;
    }

    private double jaccardSimilarity(Set<String> a, Set<String> b) {
        if (a.isEmpty() && b.isEmpty()) {
            return 1.0;
        }
        Set<String> intersection = new HashSet<>(a);
        intersection.retainAll(b);

        Set<String> union = new HashSet<>(a);
        union.addAll(b);

        return union.isEmpty() ? 0.0 : (double) intersection.size() / union.size();
    }

    private String normalizeText(String text) {
        return text.toLowerCase(Locale.ROOT)
                .replaceAll("[^a-z0-9\\s]", " ")
                .replaceAll("\\s+", " ")
                .trim();
    }

    private Set<String> tokenizeWords(String normalizedText) {
        if (normalizedText.isBlank()) {
            return Set.of();
        }
        return new HashSet<>(Arrays.asList(normalizedText.split(" ")));
    }
}
