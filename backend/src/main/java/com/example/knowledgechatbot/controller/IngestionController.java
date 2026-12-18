package com.example.knowledgechatbot.controller;

import com.example.knowledgechatbot.dto.IngestionResponse;
import com.example.knowledgechatbot.service.DocumentIngestionService;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/ingest")
public class IngestionController {

    private final DocumentIngestionService documentIngestionService;

    public IngestionController(DocumentIngestionService documentIngestionService) {
        this.documentIngestionService = documentIngestionService;
    }

    @PostMapping
    public ResponseEntity<IngestionResponse> ingestKnowledgeBase() {
        return ResponseEntity.ok(documentIngestionService.ingestKnowledgeBase());
    }
}
