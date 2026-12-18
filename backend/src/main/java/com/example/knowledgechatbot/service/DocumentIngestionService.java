package com.example.knowledgechatbot.service;

import com.example.knowledgechatbot.config.AiProperties;
import com.example.knowledgechatbot.dto.IngestionResponse;
import com.example.knowledgechatbot.entity.KnowledgeChunk;
import com.example.knowledgechatbot.model.LoadedDocument;
import com.example.knowledgechatbot.rag.DocumentChunker;
import com.example.knowledgechatbot.rag.DocumentLoader;
import com.example.knowledgechatbot.repository.KnowledgeChunkRepository;
import com.example.knowledgechatbot.usage.CostCalculationService;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.stereotype.Service;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.List;

@Service
public class DocumentIngestionService implements ApplicationRunner {

    private static final Logger log = LoggerFactory.getLogger(DocumentIngestionService.class);

    private final DocumentLoader documentLoader;
    private final DocumentChunker documentChunker;
    private final EmbeddingService embeddingService;
    private final KnowledgeChunkRepository knowledgeChunkRepository;
    private final CostCalculationService costCalculationService;
    private final AiProperties aiProperties;

    public DocumentIngestionService(
            DocumentLoader documentLoader,
            DocumentChunker documentChunker,
            EmbeddingService embeddingService,
            KnowledgeChunkRepository knowledgeChunkRepository,
            CostCalculationService costCalculationService,
            AiProperties aiProperties
    ) {
        this.documentLoader = documentLoader;
        this.documentChunker = documentChunker;
        this.embeddingService = embeddingService;
        this.knowledgeChunkRepository = knowledgeChunkRepository;
        this.costCalculationService = costCalculationService;
        this.aiProperties = aiProperties;
    }

    @Override
    public void run(ApplicationArguments args) {
        if (!aiProperties.getIngestion().isRunOnStartup()) {
            log.info("Startup knowledge base ingestion is disabled.");
            return;
        }
        try {
            IngestionResponse response = ingestKnowledgeBase();
            log.info(
                    "Startup ingestion finished: processed={}, skipped={}, chunks={}, embeddings={}, errors={}",
                    response.documentsProcessed(),
                    response.documentsSkipped(),
                    response.chunksGenerated(),
                    response.embeddingsStored(),
                    response.errors().size()
            );
            if (!response.errors().isEmpty() && aiProperties.getIngestion().isFailFast()) {
                throw new IllegalStateException("Startup ingestion failed: " + String.join("; ", response.errors()));
            }
        } catch (Exception ex) {
            if (aiProperties.getIngestion().isFailFast()) {
                throw ex;
            }
            log.warn("Startup ingestion skipped or failed (fail-fast=false): {}", ex.getMessage());
        }
    }

    public IngestionResponse ingestKnowledgeBase() {
        List<LoadedDocument> documents = documentLoader.loadDocuments();

        int processed = 0;
        int skipped = 0;
        int chunksGenerated = 0;
        int embeddingsStored = 0;
        int embeddingTokens = 0;
        List<String> errors = new ArrayList<>();

        for (LoadedDocument doc : documents) {
            try {
                List<KnowledgeChunk> existing = knowledgeChunkRepository.findByDocumentName(doc.filename());
                boolean alreadyUpToDate = !existing.isEmpty()
                        && existing.stream().allMatch(c -> doc.contentHash().equals(c.getContentHash())
                        && c.getEmbedding() != null && !c.getEmbedding().isEmpty());

                if (alreadyUpToDate) {
                    skipped++;
                    continue;
                }

                if (!existing.isEmpty()) {
                    knowledgeChunkRepository.deleteByDocumentName(doc.filename());
                }

                List<KnowledgeChunk> newChunks = documentChunker.chunkDocument(doc);
                chunksGenerated += newChunks.size();

                for (KnowledgeChunk chunk : newChunks) {
                    EmbeddingService.EmbeddingResult embedding = embeddingService.generateEmbedding(chunk.getContent());
                    chunk.setEmbedding(embedding.vector());
                    embeddingTokens += embedding.tokensUsed();
                }

                knowledgeChunkRepository.saveAll(newChunks);
                embeddingsStored += newChunks.size();
                processed++;
            } catch (Exception ex) {
                log.error("Failed to ingest document {}: {}", doc.filename(), ex.getMessage());
                errors.add(doc.filename() + ": " + ex.getMessage());
            }
        }

        BigDecimal embeddingCost = costCalculationService.calculateEmbeddingCost(embeddingTokens);
        return new IngestionResponse(
                processed,
                skipped,
                chunksGenerated,
                embeddingsStored,
                embeddingTokens,
                embeddingCost,
                costCalculationService.getCurrency(),
                errors
        );
    }
}
