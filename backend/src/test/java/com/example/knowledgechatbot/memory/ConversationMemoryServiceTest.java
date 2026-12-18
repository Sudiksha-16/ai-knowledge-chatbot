package com.example.knowledgechatbot.memory;

import com.example.knowledgechatbot.config.AiProperties;
import com.example.knowledgechatbot.entity.Conversation;
import com.example.knowledgechatbot.entity.Message;
import com.example.knowledgechatbot.model.ExecutionMode;
import com.example.knowledgechatbot.model.MemoryContext;
import com.example.knowledgechatbot.model.MessageRole;
import com.example.knowledgechatbot.repository.ConversationRepository;
import com.example.knowledgechatbot.repository.MessageRepository;
import com.example.knowledgechatbot.usage.TokenTrackingService;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.time.Instant;
import java.util.ArrayList;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class ConversationMemoryServiceTest {

    @Mock
    private MessageRepository messageRepository;
    @Mock
    private ConversationRepository conversationRepository;

    @Test
    void enforcesRecentMessageWindowSummarizesOlderTurnsAndRespectsHistoryTokenLimit() {
        AiProperties properties = new AiProperties();
        properties.getMemory().setRecentExchanges(2); // 4 messages window
        properties.setMaxHistoryTokens(200);

        TokenTrackingService tokenTrackingService = new TokenTrackingService(properties);
        ConversationSummaryService summaryService = new ConversationSummaryService(tokenTrackingService);
        ConversationMemoryService memoryService = new ConversationMemoryService(
                messageRepository, conversationRepository, summaryService, tokenTrackingService, properties
        );

        Conversation conversation = new Conversation();
        conversation.setId("conv-1");
        conversation.setUserId("demo-user");

        List<Message> messages = new ArrayList<>();
        for (int i = 1; i <= 6; i++) {
            Message userMsg = new Message();
            userMsg.setConversationId("conv-1");
            userMsg.setRole(MessageRole.USER);
            userMsg.setContent("Question " + i + " about leave policy");
            userMsg.setTimestamp(Instant.now().plusSeconds(i * 2L));
            messages.add(userMsg);

            Message assistantMsg = new Message();
            assistantMsg.setConversationId("conv-1");
            assistantMsg.setRole(MessageRole.ASSISTANT);
            assistantMsg.setContent("Answer " + i + " from leave policy");
            assistantMsg.setSources(List.of("Employee_Leave_Policy.txt"));
            assistantMsg.setTimestamp(Instant.now().plusSeconds(i * 2L + 1));
            messages.add(assistantMsg);
        }

        when(messageRepository.findByConversationIdOrderByTimestampAsc("conv-1")).thenReturn(messages);

        memoryService.updateSummaryIfNeeded(conversation);
        verify(conversationRepository).save(conversation);
        assertThat(conversation.getSummary()).contains("Earlier conversation summary:");
        assertThat(conversation.getSummarizedMessageCount()).isEqualTo(8);

        MemoryContext context = memoryService.loadMemoryContext(conversation, ExecutionMode.OPTIMIZED);
        assertThat(context.summary()).isNotBlank();
        assertThat(context.recentMessages()).hasSizeLessThanOrEqualTo(4);
        assertThat(context.totalHistoryTokens()).isLessThanOrEqualTo(200);
    }
}
