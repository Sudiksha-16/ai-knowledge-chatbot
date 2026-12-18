package com.example.knowledgechatbot.memory;

import com.example.knowledgechatbot.config.AiProperties;
import com.example.knowledgechatbot.entity.Conversation;
import com.example.knowledgechatbot.entity.Message;
import com.example.knowledgechatbot.model.ExecutionMode;
import com.example.knowledgechatbot.model.MemoryContext;
import com.example.knowledgechatbot.repository.ConversationRepository;
import com.example.knowledgechatbot.repository.MessageRepository;
import com.example.knowledgechatbot.usage.TokenTrackingService;
import org.springframework.stereotype.Service;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

@Service
public class ConversationMemoryService {

    private final MessageRepository messageRepository;
    private final ConversationRepository conversationRepository;
    private final ConversationSummaryService summaryService;
    private final TokenTrackingService tokenTrackingService;
    private final AiProperties aiProperties;

    public ConversationMemoryService(
            MessageRepository messageRepository,
            ConversationRepository conversationRepository,
            ConversationSummaryService summaryService,
            TokenTrackingService tokenTrackingService,
            AiProperties aiProperties
    ) {
        this.messageRepository = messageRepository;
        this.conversationRepository = conversationRepository;
        this.summaryService = summaryService;
        this.tokenTrackingService = tokenTrackingService;
        this.aiProperties = aiProperties;
    }

    public MemoryContext loadMemoryContext(Conversation conversation, ExecutionMode mode) {
        List<Message> allMessages = messageRepository.findByConversationIdOrderByTimestampAsc(conversation.getId());
        if (allMessages.isEmpty()) {
            return MemoryContext.empty();
        }

        boolean baseline = mode == ExecutionMode.BASELINE;
        int recentExchanges = baseline
                ? aiProperties.getBaseline().getRecentExchanges()
                : aiProperties.getMemory().getRecentExchanges();
        int maxHistoryTokens = baseline
                ? aiProperties.getBaseline().getMaxHistoryTokens()
                : aiProperties.getMaxHistoryTokens();
        boolean useSummarization = !baseline || aiProperties.getBaseline().isSummarizationEnabled();

        int windowSize = Math.max(2, recentExchanges * 2);
        int startIndex = Math.max(0, allMessages.size() - windowSize);

        String summary = "";
        int summaryTokens = 0;
        if (useSummarization && startIndex > 0) {
            if (conversation.getSummary() != null && !conversation.getSummary().isBlank()) {
                summary = conversation.getSummary();
            } else {
                summary = summaryService.summarizeOlderMessages(allMessages.subList(0, startIndex));
            }
            summaryTokens = tokenTrackingService.countTokens(summary);
            if (summaryTokens > maxHistoryTokens) {
                summary = tokenTrackingService.truncateToTokenLimit(summary, maxHistoryTokens);
                summaryTokens = tokenTrackingService.countTokens(summary);
            }
        }

        List<Message> windowMessages = allMessages.subList(startIndex, allMessages.size());
        List<Message> selectedRecent = new ArrayList<>();
        int remainingBudget = Math.max(0, maxHistoryTokens - summaryTokens);
        int usedRecentTokens = 0;

        for (int i = windowMessages.size() - 1; i >= 0; i--) {
            Message msg = windowMessages.get(i);
            int msgTokens = tokenTrackingService.countTokens(msg.getContent()) + 4;
            if (usedRecentTokens + msgTokens <= remainingBudget) {
                selectedRecent.add(msg);
                usedRecentTokens += msgTokens;
            } else {
                break;
            }
        }
        Collections.reverse(selectedRecent);

        return new MemoryContext(
                summary,
                summaryTokens,
                selectedRecent,
                usedRecentTokens,
                summaryTokens + usedRecentTokens
        );
    }

    public void updateSummaryIfNeeded(Conversation conversation) {
        List<Message> allMessages = messageRepository.findByConversationIdOrderByTimestampAsc(conversation.getId());
        int windowSize = Math.max(2, aiProperties.getMemory().getRecentExchanges() * 2);
        if (allMessages.size() <= windowSize) {
            return;
        }

        int olderEndIndex = allMessages.size() - windowSize;
        if (olderEndIndex <= conversation.getSummarizedMessageCount()) {
            return;
        }

        List<Message> olderMessages = allMessages.subList(0, olderEndIndex);
        String summary = summaryService.summarizeOlderMessages(olderMessages);
        int summaryTokens = tokenTrackingService.countTokens(summary);

        conversation.setSummary(summary);
        conversation.setSummaryTokenCount(summaryTokens);
        conversation.setSummarizedMessageCount(olderEndIndex);
        conversationRepository.save(conversation);
    }
}
