package com.example.knowledgechatbot.rag;

import com.example.knowledgechatbot.config.AiProperties;
import com.example.knowledgechatbot.entity.KnowledgeChunk;
import com.example.knowledgechatbot.model.LoadedDocument;
import com.example.knowledgechatbot.usage.TokenTrackingService;
import org.springframework.stereotype.Component;

import java.time.Instant;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

@Component
public class DocumentChunker {

    private final TokenTrackingService tokenTrackingService;
    private final AiProperties aiProperties;

    public DocumentChunker(TokenTrackingService tokenTrackingService, AiProperties aiProperties) {
        this.tokenTrackingService = tokenTrackingService;
        this.aiProperties = aiProperties;
    }

    public List<KnowledgeChunk> chunkDocument(LoadedDocument document) {
        int maxChunkTokens = Math.max(50, aiProperties.getRetrieval().getChunkSize());
        int overlapTokens = Math.max(0, Math.min(aiProperties.getRetrieval().getChunkOverlap(), maxChunkTokens / 2));

        String[] paragraphs = document.content().split("\\n\\s*\\n|\\n");
        List<String> atomicUnits = new ArrayList<>();
        String policyTitle = "";

        for (String rawParagraph : paragraphs) {
            String trimmed = rawParagraph.trim();
            if (trimmed.isEmpty()) {
                continue;
            }
            if (policyTitle.isEmpty()) {
                policyTitle = trimmed;
            }
            if (tokenTrackingService.countTokens(trimmed) <= maxChunkTokens) {
                atomicUnits.add(trimmed);
            } else {
                atomicUnits.addAll(splitOversizedParagraph(trimmed, maxChunkTokens));
            }
        }

        List<String> chunkTexts = assembleChunksWithOverlap(atomicUnits, maxChunkTokens, overlapTokens);
        List<KnowledgeChunk> chunks = new ArrayList<>(chunkTexts.size());
        Instant now = Instant.now();

        for (int i = 0; i < chunkTexts.size(); i++) {
            String text = chunkTexts.get(i);
            int tokenCount = tokenTrackingService.countTokens(text);

            Map<String, Object> metadata = new LinkedHashMap<>();
            metadata.put("documentName", document.filename());
            metadata.put("policyTitle", policyTitle);
            metadata.put("chunkIndex", i);
            metadata.put("tokenCount", tokenCount);

            KnowledgeChunk chunk = new KnowledgeChunk();
            chunk.setId(UUID.randomUUID().toString());
            chunk.setDocumentName(document.filename());
            chunk.setContentHash(document.contentHash());
            chunk.setContent(text);
            chunk.setMetadata(metadata);
            chunk.setChunkIndex(i);
            chunk.setTokenCount(tokenCount);
            chunk.setIngestedAt(now);
            chunks.add(chunk);
        }

        return chunks;
    }

    private List<String> assembleChunksWithOverlap(List<String> units, int maxTokens, int overlapTokens) {
        if (units.isEmpty()) {
            return List.of();
        }

        List<String> chunks = new ArrayList<>();
        List<String> currentUnits = new ArrayList<>();
        int currentTokens = 0;

        for (String unit : units) {
            int unitTokens = tokenTrackingService.countTokens(unit);
            if (!currentUnits.isEmpty() && currentTokens + unitTokens > maxTokens) {
                chunks.add(String.join("\n", currentUnits));

                List<String> overlapUnits = new ArrayList<>();
                int overlapAccumulated = 0;
                if (overlapTokens > 0) {
                    for (int i = currentUnits.size() - 1; i >= 0; i--) {
                        String prevUnit = currentUnits.get(i);
                        int prevTokens = tokenTrackingService.countTokens(prevUnit);
                        if (overlapAccumulated + prevTokens <= overlapTokens) {
                            overlapUnits.add(0, prevUnit);
                            overlapAccumulated += prevTokens;
                        } else {
                            break;
                        }
                    }
                }
                currentUnits = new ArrayList<>(overlapUnits);
                currentTokens = overlapAccumulated;
            }
            currentUnits.add(unit);
            currentTokens += unitTokens;
        }

        if (!currentUnits.isEmpty()) {
            chunks.add(String.join("\n", currentUnits));
        }

        return chunks;
    }

    private List<String> splitOversizedParagraph(String paragraph, int maxTokens) {
        String[] words = paragraph.split("\\s+");
        List<String> parts = new ArrayList<>();
        StringBuilder current = new StringBuilder();

        for (String word : words) {
            String candidate = current.isEmpty() ? word : current + " " + word;
            if (!current.isEmpty() && tokenTrackingService.countTokens(candidate) > maxTokens) {
                parts.add(current.toString());
                current = new StringBuilder(word);
            } else {
                current = new StringBuilder(candidate);
            }
        }
        if (!current.isEmpty()) {
            parts.add(current.toString());
        }
        return parts;
    }
}
