package com.example.knowledgechatbot.service;

import com.example.knowledgechatbot.dto.ConversationDetailResponse;
import com.example.knowledgechatbot.dto.ConversationResponse;
import com.example.knowledgechatbot.entity.Conversation;
import com.example.knowledgechatbot.entity.Message;
import com.example.knowledgechatbot.exception.ResourceNotFoundException;
import com.example.knowledgechatbot.model.MessageRole;
import com.example.knowledgechatbot.repository.ConversationRepository;
import com.example.knowledgechatbot.repository.MessageRepository;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.time.Instant;
import java.util.List;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class ConversationServiceTest {

    @Mock
    private ConversationRepository conversationRepository;
    @Mock
    private MessageRepository messageRepository;

    @Test
    void createsListsRetrievesAndDeletesConversationsIsolatedByUser() {
        ConversationService service = new ConversationService(conversationRepository, messageRepository);

        when(conversationRepository.save(any(Conversation.class))).thenAnswer(inv -> inv.getArgument(0));

        ConversationResponse created = service.createConversation("user-a");
        assertThat(created.conversationId()).isNotBlank();
        assertThat(created.title()).isEqualTo("New Conversation");

        Conversation conv = new Conversation();
        conv.setId("conv-1");
        conv.setUserId("user-a");
        conv.setTitle("Leave query");
        conv.setCreatedAt(Instant.now());
        conv.setUpdatedAt(Instant.now());

        Message msg = new Message();
        msg.setId("m-1");
        msg.setConversationId("conv-1");
        msg.setRole(MessageRole.USER);
        msg.setContent("How many leave days?");
        msg.setTimestamp(Instant.now());

        when(conversationRepository.findByIdAndUserId("conv-1", "user-a")).thenReturn(Optional.of(conv));
        when(messageRepository.findByConversationIdOrderByTimestampAsc("conv-1")).thenReturn(List.of(msg));

        ConversationDetailResponse detail = service.getConversationDetails("conv-1", "user-a");
        assertThat(detail.messages()).hasSize(1);

        when(conversationRepository.findByIdAndUserId("conv-1", "user-b")).thenReturn(Optional.empty());
        assertThatThrownBy(() -> service.getConversationDetails("conv-1", "user-b"))
                .isInstanceOf(ResourceNotFoundException.class);

        service.deleteConversation("conv-1", "user-a");
        verify(messageRepository).deleteByConversationId("conv-1");
        verify(conversationRepository).delete(conv);
    }
}
