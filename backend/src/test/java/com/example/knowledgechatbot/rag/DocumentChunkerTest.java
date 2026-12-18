package com.example.knowledgechatbot.rag;

import com.example.knowledgechatbot.config.AiProperties;
import com.example.knowledgechatbot.entity.KnowledgeChunk;
import com.example.knowledgechatbot.model.LoadedDocument;
import com.example.knowledgechatbot.usage.TokenTrackingService;
import org.junit.jupiter.api.Test;

import java.time.Instant;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

class DocumentChunkerTest {

    @Test
    void splitsDocumentWithinConfiguredTokenLimitsAndPreservesMetadata() {
        AiProperties properties = new AiProperties();
        properties.getRetrieval().setChunkSize(60);
        properties.getRetrieval().setChunkOverlap(15);

        TokenTrackingService tokenTrackingService = new TokenTrackingService(properties);
        DocumentChunker chunker = new DocumentChunker(tokenTrackingService, properties);

        String content = """
                Employee Leave Policy

                1. Eligible employees receive 24 working days of annual leave per calendar year.
                2. Up to 5 unused annual leave days may be carried forward into the following calendar year.
                3. Eligible employees receive 12 working days of sick leave per calendar year.
                4. Planned leave should normally be submitted through the employee leave system before the leave starts.
                5. Leave is subject to manager approval and team coverage.
                """;

        LoadedDocument document = new LoadedDocument(
                "Employee_Leave_Policy.txt",
                content.trim(),
                "abc123",
                Instant.now()
        );

        List<KnowledgeChunk> chunks = chunker.chunkDocument(document);

        assertThat(chunks).hasSizeGreaterThan(1);
        assertThat(chunks).allSatisfy(chunk -> {
            assertThat(chunk.getDocumentName()).isEqualTo("Employee_Leave_Policy.txt");
            assertThat(chunk.getContentHash()).isEqualTo("abc123");
            assertThat(chunk.getTokenCount()).isLessThanOrEqualTo(60);
            assertThat(chunk.getMetadata()).containsEntry("documentName", "Employee_Leave_Policy.txt");
        });
        assertThat(chunks.get(0).getChunkIndex()).isZero();
        assertThat(chunks.get(1).getChunkIndex()).isEqualTo(1);
    }
}
