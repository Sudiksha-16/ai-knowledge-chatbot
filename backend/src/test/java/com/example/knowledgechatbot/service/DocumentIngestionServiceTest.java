package com.example.knowledgechatbot.service;

import com.example.knowledgechatbot.config.AiProperties;
import com.example.knowledgechatbot.dto.IngestionResponse;
import com.example.knowledgechatbot.entity.KnowledgeChunk;
import com.example.knowledgechatbot.model.LoadedDocument;
import com.example.knowledgechatbot.rag.DocumentChunker;
import com.example.knowledgechatbot.rag.DocumentLoader;
import com.example.knowledgechatbot.repository.KnowledgeChunkRepository;
import com.example.knowledgechatbot.usage.CostCalculationService;
import com.example.knowledgechatbot.usage.TokenTrackingService;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.time.Instant;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.anyList;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class DocumentIngestionServiceTest {

    @Mock
    private DocumentLoader documentLoader;
    @Mock
    private EmbeddingService embeddingService;
    @Mock
    private KnowledgeChunkRepository knowledgeChunkRepository;

    @Test
    void ingestsNewDocumentAndSkipsUnchangedDocumentOnSubsequentRun() {
        AiProperties properties = new AiProperties();
        TokenTrackingService tokenTrackingService = new TokenTrackingService(properties);
        DocumentChunker chunker = new DocumentChunker(tokenTrackingService, properties);
        CostCalculationService costService = new CostCalculationService(properties);

        DocumentIngestionService ingestionService = new DocumentIngestionService(
                documentLoader,
                chunker,
                embeddingService,
                knowledgeChunkRepository,
                costService,
                properties
        );

        LoadedDocument doc = new LoadedDocument(
                "Employee_Leave_Policy.txt",
                "Employee Leave Policy\n\n1. Eligible employees receive 24 working days of annual leave per calendar year.",
                "hash-1",
                Instant.now()
        );
        when(documentLoader.loadDocuments()).thenReturn(List.of(doc));
        when(knowledgeChunkRepository.findByDocumentName("Employee_Leave_Policy.txt")).thenReturn(List.of());
        when(embeddingService.generateEmbedding(anyString()))
                .thenReturn(new EmbeddingService.EmbeddingResult(List.of(0.1, 0.2, 0.3), 12));

        IngestionResponse firstRun = ingestionService.ingestKnowledgeBase();
        assertThat(firstRun.documentsProcessed()).isEqualTo(1);
        assertThat(firstRun.documentsSkipped()).isZero();
        assertThat(firstRun.embeddingsStored()).isEqualTo(1);
        assertThat(firstRun.errors()).isEmpty();
        verify(knowledgeChunkRepository).saveAll(anyList());

        KnowledgeChunk existingChunk = new KnowledgeChunk();
        existingChunk.setDocumentName("Employee_Leave_Policy.txt");
        existingChunk.setContentHash("hash-1");
        existingChunk.setEmbedding(List.of(0.1, 0.2, 0.3));
        when(knowledgeChunkRepository.findByDocumentName("Employee_Leave_Policy.txt"))
                .thenReturn(List.of(existingChunk));

        IngestionResponse secondRun = ingestionService.ingestKnowledgeBase();
        assertThat(secondRun.documentsProcessed()).isZero();
        assertThat(secondRun.documentsSkipped()).isEqualTo(1);
        verify(knowledgeChunkRepository, never()).deleteByDocumentName(anyString());
    }
}
