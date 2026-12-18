package com.example.knowledgechatbot.controller;

import com.example.knowledgechatbot.dto.ConversationDetailResponse;
import com.example.knowledgechatbot.dto.ConversationResponse;
import com.example.knowledgechatbot.exception.ResourceNotFoundException;
import com.example.knowledgechatbot.security.UserIdentityResolver;
import com.example.knowledgechatbot.service.ConversationService;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.boot.test.mock.mockito.MockBean;
import org.springframework.context.annotation.Import;
import org.springframework.test.web.servlet.MockMvc;

import java.time.Instant;
import java.util.List;

import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@WebMvcTest(ConversationController.class)
@Import(UserIdentityResolver.class)
class ConversationControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @MockBean
    private ConversationService conversationService;

    @Test
    void supportsConversationCrudEndpointsAnd404() throws Exception {
        ConversationResponse conv = new ConversationResponse("conv-1", "New Conversation", Instant.now(), Instant.now());
        when(conversationService.createConversation(anyString())).thenReturn(conv);
        when(conversationService.listConversations(anyString())).thenReturn(List.of(conv));
        when(conversationService.getConversationDetails(eq("conv-1"), anyString()))
                .thenReturn(new ConversationDetailResponse("conv-1", "New Conversation", Instant.now(), Instant.now(), "", List.of()));
        when(conversationService.getConversationDetails(eq("missing"), anyString()))
                .thenThrow(new ResourceNotFoundException("Conversation not found"));

        mockMvc.perform(post("/api/conversations"))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.conversationId").value("conv-1"));

        mockMvc.perform(get("/api/conversations"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].conversationId").value("conv-1"));

        mockMvc.perform(get("/api/conversations/conv-1"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.conversationId").value("conv-1"));

        mockMvc.perform(get("/api/conversations/missing"))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.code").value("RESOURCE_NOT_FOUND"));

        mockMvc.perform(delete("/api/conversations/conv-1"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.conversationId").value("conv-1"));
    }
}
