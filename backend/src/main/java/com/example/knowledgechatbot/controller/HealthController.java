package com.example.knowledgechatbot.controller;

import com.example.knowledgechatbot.dto.HealthResponse;
import com.example.knowledgechatbot.repository.KnowledgeChunkRepository;
import org.bson.Document;
import org.springframework.data.mongodb.core.MongoTemplate;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.time.Instant;

@RestController
@RequestMapping("/api/health")
public class HealthController {

    private final MongoTemplate mongoTemplate;
    private final KnowledgeChunkRepository knowledgeChunkRepository;

    public HealthController(MongoTemplate mongoTemplate, KnowledgeChunkRepository knowledgeChunkRepository) {
        this.mongoTemplate = mongoTemplate;
        this.knowledgeChunkRepository = knowledgeChunkRepository;
    }

    @GetMapping
    public ResponseEntity<HealthResponse> health() {
        String dbStatus = "UP";
        long chunkCount = 0;
        try {
            mongoTemplate.executeCommand(new Document("ping", 1));
            chunkCount = knowledgeChunkRepository.count();
        } catch (Exception ex) {
            dbStatus = "DOWN";
        }

        String overall = "UP".equals(dbStatus) ? "UP" : "DEGRADED";
        return ResponseEntity.ok(new HealthResponse(
                overall,
                "knowledge-chatbot",
                dbStatus,
                chunkCount,
                Instant.now()
        ));
    }
}
