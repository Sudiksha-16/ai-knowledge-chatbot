package com.example.knowledgechatbot.rag;

import com.example.knowledgechatbot.config.AiProperties;
import com.example.knowledgechatbot.entity.Message;
import com.example.knowledgechatbot.model.ExecutionMode;
import com.example.knowledgechatbot.model.MemoryContext;
import com.example.knowledgechatbot.model.MessageRole;
import com.example.knowledgechatbot.model.RetrievedChunk;
import com.example.knowledgechatbot.service.EmbeddingService;
import org.springframework.stereotype.Service;

import java.util.List;
import java.util.Locale;
import java.util.Set;

@Service
public class RetrievalService {

    private static final Set<String> FOLLOW_UP_MARKERS = Set.of(
            "it", "that", "those", "them", "they", "this", "what about", "how about", "and", "carry forward"
    );

    private final EmbeddingService embeddingService;
    private final VectorSearchService vectorSearchService;
    private final ContextFilter contextFilter;
    private final AiProperties aiProperties;

    public RetrievalService(
            EmbeddingService embeddingService,
            VectorSearchService vectorSearchService,
            ContextFilter contextFilter,
            AiProperties aiProperties
    ) {
        this.embeddingService = embeddingService;
        this.vectorSearchService = vectorSearchService;
        this.contextFilter = contextFilter;
        this.aiProperties = aiProperties;
    }

    public String normalizeQuestion(String rawQuestion) {
        if (rawQuestion == null) {
            return "";
        }
        return rawQuestion.trim().replaceAll("\\s+", " ");
    }

    public String buildRetrievalQuery(String normalizedQuestion, MemoryContext memoryContext) {
        if (memoryContext == null || memoryContext.recentMessages() == null || memoryContext.recentMessages().isEmpty()) {
            return normalizedQuestion;
        }
        if (!looksLikeFollowUp(normalizedQuestion)) {
            return normalizedQuestion;
        }

        String lastUserQuestion = "";
        for (int i = memoryContext.recentMessages().size() - 1; i >= 0; i--) {
            Message msg = memoryContext.recentMessages().get(i);
            if (msg.getRole() == MessageRole.USER && msg.getContent() != null && !msg.getContent().isBlank()) {
                lastUserQuestion = normalizeQuestion(msg.getContent());
                break;
            }
        }

        if (lastUserQuestion.isEmpty()) {
            return normalizedQuestion;
        }
        return lastUserQuestion + " " + normalizedQuestion;
    }

    public List<RetrievedChunk> retrieveRelevantContext(
            String normalizedQuestion,
            MemoryContext memoryContext,
            ExecutionMode mode,
            int availableContextBudget
    ) {
        String retrievalQuery = buildRetrievalQuery(normalizedQuestion, memoryContext);
        EmbeddingService.EmbeddingResult queryEmbedding = embeddingService.generateEmbedding(retrievalQuery);

        int topK = mode == ExecutionMode.BASELINE
                ? aiProperties.getBaseline().getTopK()
                : aiProperties.getRetrieval().getTopK();

        List<RetrievedChunk> rawResults = vectorSearchService.search(queryEmbedding.vector(), topK);
        return contextFilter.filterAndDeduplicate(rawResults, mode, availableContextBudget);
    }

    private boolean looksLikeFollowUp(String question) {
        String lower = question.toLowerCase(Locale.ROOT);
        if (question.split("\\s+").length <= 7) {
            return true;
        }
        for (String marker : FOLLOW_UP_MARKERS) {
            if (lower.contains(marker)) {
                return true;
            }
        }
        return false;
    }
}
