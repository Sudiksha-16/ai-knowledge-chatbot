package com.example.knowledgechatbot.service;

import com.example.knowledgechatbot.dto.ConversationDetailResponse;
import com.example.knowledgechatbot.dto.ConversationResponse;
import com.example.knowledgechatbot.dto.MessageResponse;
import com.example.knowledgechatbot.dto.UsageSummaryDto;
import com.example.knowledgechatbot.entity.Conversation;
import com.example.knowledgechatbot.entity.Message;
import com.example.knowledgechatbot.exception.ResourceNotFoundException;
import com.example.knowledgechatbot.model.MessageRole;
import com.example.knowledgechatbot.repository.ConversationRepository;
import com.example.knowledgechatbot.repository.MessageRepository;
import org.springframework.stereotype.Service;

import java.time.Instant;
import java.util.List;
import java.util.UUID;

@Service
public class ConversationService {

    private static final String DEFAULT_TITLE = "New Conversation";

    private final ConversationRepository conversationRepository;
    private final MessageRepository messageRepository;

    public ConversationService(
            ConversationRepository conversationRepository,
            MessageRepository messageRepository
    ) {
        this.conversationRepository = conversationRepository;
        this.messageRepository = messageRepository;
    }

    public ConversationResponse createConversation(String userId) {
        Conversation conversation = createConversationEntity(userId, DEFAULT_TITLE);
        return toResponse(conversation);
    }

    public Conversation getOrCreateConversation(String conversationId, String userId, String firstMessage) {
        if (conversationId == null || conversationId.isBlank()) {
            return createConversationEntity(userId, deriveTitle(firstMessage));
        }

        Conversation existing = conversationRepository.findByIdAndUserId(conversationId, userId)
                .orElseThrow(() -> new ResourceNotFoundException(
                        "Conversation not found for id=" + conversationId
                ));

        if (DEFAULT_TITLE.equals(existing.getTitle()) && firstMessage != null && !firstMessage.isBlank()) {
            existing.setTitle(deriveTitle(firstMessage));
            existing.setUpdatedAt(Instant.now());
            return conversationRepository.save(existing);
        }
        return existing;
    }

    public List<ConversationResponse> listConversations(String userId) {
        return conversationRepository.findByUserIdOrderByUpdatedAtDesc(userId).stream()
                .map(this::toResponse)
                .toList();
    }

    public ConversationDetailResponse getConversationDetails(String conversationId, String userId) {
        Conversation conversation = conversationRepository.findByIdAndUserId(conversationId, userId)
                .orElseThrow(() -> new ResourceNotFoundException("Conversation not found for id=" + conversationId));

        List<MessageResponse> messages = messageRepository
                .findByConversationIdOrderByTimestampAsc(conversation.getId())
                .stream()
                .map(this::toMessageResponse)
                .toList();

        return new ConversationDetailResponse(
                conversation.getId(),
                conversation.getTitle(),
                conversation.getCreatedAt(),
                conversation.getUpdatedAt(),
                conversation.getSummary(),
                messages
        );
    }

    public void deleteConversation(String conversationId, String userId) {
        Conversation conversation = conversationRepository.findByIdAndUserId(conversationId, userId)
                .orElseThrow(() -> new ResourceNotFoundException("Conversation not found for id=" + conversationId));
        messageRepository.deleteByConversationId(conversation.getId());
        conversationRepository.delete(conversation);
    }

    public Message saveUserMessage(Conversation conversation, String content) {
        Instant now = Instant.now();
        Message message = new Message();
        message.setId(UUID.randomUUID().toString());
        message.setConversationId(conversation.getId());
        message.setRole(MessageRole.USER);
        message.setContent(content);
        message.setSources(List.of());
        message.setTimestamp(now);

        conversation.setUpdatedAt(now);
        conversationRepository.save(conversation);
        return messageRepository.save(message);
    }

    public Message saveAssistantMessage(
            Conversation conversation,
            String content,
            List<String> sources,
            Message.MessageTokenUsage tokenUsage
    ) {
        Instant now = Instant.now();
        Message message = new Message();
        message.setId(UUID.randomUUID().toString());
        message.setConversationId(conversation.getId());
        message.setRole(MessageRole.ASSISTANT);
        message.setContent(content);
        message.setSources(sources != null ? sources : List.of());
        message.setTokenUsage(tokenUsage);
        message.setTimestamp(now);

        conversation.setUpdatedAt(now);
        conversationRepository.save(conversation);
        return messageRepository.save(message);
    }

    private Conversation createConversationEntity(String userId, String title) {
        Instant now = Instant.now();
        Conversation conversation = new Conversation();
        conversation.setId(UUID.randomUUID().toString());
        conversation.setUserId(userId);
        conversation.setTitle(title);
        conversation.setCreatedAt(now);
        conversation.setUpdatedAt(now);
        conversation.setSummary("");
        conversation.setSummaryTokenCount(0);
        conversation.setSummarizedMessageCount(0);
        return conversationRepository.save(conversation);
    }

    private String deriveTitle(String firstMessage) {
        if (firstMessage == null || firstMessage.isBlank()) {
            return DEFAULT_TITLE;
        }
        String normalized = firstMessage.trim().replaceAll("\\s+", " ");
        return normalized.length() > 60 ? normalized.substring(0, 57) + "..." : normalized;
    }

    private ConversationResponse toResponse(Conversation conversation) {
        return new ConversationResponse(
                conversation.getId(),
                conversation.getTitle(),
                conversation.getCreatedAt(),
                conversation.getUpdatedAt()
        );
    }

    private MessageResponse toMessageResponse(Message message) {
        UsageSummaryDto usageDto = null;
        if (message.getTokenUsage() != null) {
            Message.MessageTokenUsage u = message.getTokenUsage();
            usageDto = new UsageSummaryDto(
                    u.getInputTokens(),
                    u.getContextTokens(),
                    u.getHistoryTokens(),
                    u.getOutputTokens(),
                    u.getTotalTokens(),
                    u.getEstimatedCost(),
                    u.getCurrency(),
                    u.isEstimated()
            );
        }
        return new MessageResponse(
                message.getId(),
                message.getRole(),
                message.getContent(),
                message.getSources() != null ? message.getSources() : List.of(),
                message.getTimestamp(),
                usageDto
        );
    }
}
