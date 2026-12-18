package com.example.knowledgechatbot.rag;

import com.example.knowledgechatbot.config.AiProperties;
import com.example.knowledgechatbot.model.RetrievedChunk;
import com.mongodb.client.AggregateIterable;
import org.bson.Document;
import org.springframework.data.mongodb.core.MongoTemplate;
import org.springframework.stereotype.Service;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Map;

@Service
public class VectorSearchService {

    private final MongoTemplate mongoTemplate;
    private final AiProperties aiProperties;

    public VectorSearchService(MongoTemplate mongoTemplate, AiProperties aiProperties) {
        this.mongoTemplate = mongoTemplate;
        this.aiProperties = aiProperties;
    }

    public List<RetrievedChunk> search(List<Double> queryVector, int topK) {
        if (queryVector == null || queryVector.isEmpty() || topK <= 0) {
            return List.of();
        }

        int numCandidates = Math.max(topK * 5, aiProperties.getRetrieval().getNumCandidates());

        Document vectorSearchStage = new Document("$vectorSearch",
                new Document("index", aiProperties.getVectorIndexName())
                        .append("path", "embedding")
                        .append("queryVector", queryVector)
                        .append("numCandidates", numCandidates)
                        .append("limit", topK)
        );

        Document projectStage = new Document("$project",
                new Document("_id", 1)
                        .append("documentName", 1)
                        .append("chunkIndex", 1)
                        .append("content", 1)
                        .append("tokenCount", 1)
                        .append("metadata", 1)
                        .append("score", new Document("$meta", "vectorSearchScore"))
        );

        AggregateIterable<Document> results = mongoTemplate
                .getCollection("knowledge_chunks")
                .aggregate(List.of(vectorSearchStage, projectStage));

        List<RetrievedChunk> chunks = new ArrayList<>();
        for (Document doc : results) {
            Object rawId = doc.get("_id");
            String chunkId = rawId != null ? rawId.toString() : "";
            String documentName = doc.getString("documentName");
            int chunkIndex = doc.getInteger("chunkIndex", 0);
            String content = doc.getString("content");
            int tokenCount = doc.getInteger("tokenCount", 0);
            double score = doc.get("score") instanceof Number n ? n.doubleValue() : 0.0;

            Object rawMeta = doc.get("metadata");
            @SuppressWarnings("unchecked")
            Map<String, Object> metadata = rawMeta instanceof Map<?, ?> map
                    ? (Map<String, Object>) map
                    : Collections.emptyMap();

            chunks.add(new RetrievedChunk(
                    chunkId,
                    documentName,
                    chunkIndex,
                    content,
                    tokenCount,
                    score,
                    metadata
            ));
        }

        return chunks;
    }
}
