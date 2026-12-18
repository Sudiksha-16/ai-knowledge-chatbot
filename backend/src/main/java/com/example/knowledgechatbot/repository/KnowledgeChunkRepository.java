package com.example.knowledgechatbot.repository;

import com.example.knowledgechatbot.entity.KnowledgeChunk;
import org.springframework.data.mongodb.repository.MongoRepository;

import java.util.List;

public interface KnowledgeChunkRepository extends MongoRepository<KnowledgeChunk, String> {

    List<KnowledgeChunk> findByDocumentName(String documentName);

    void deleteByDocumentName(String documentName);

    long countByDocumentName(String documentName);
}
