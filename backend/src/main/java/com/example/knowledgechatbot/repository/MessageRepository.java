package com.example.knowledgechatbot.repository;

import com.example.knowledgechatbot.entity.Message;
import org.springframework.data.mongodb.repository.MongoRepository;

import java.util.List;

public interface MessageRepository extends MongoRepository<Message, String> {

    List<Message> findByConversationIdOrderByTimestampAsc(String conversationId);

    void deleteByConversationId(String conversationId);
}
