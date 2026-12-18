package com.example.knowledgechatbot.controller;

import com.example.knowledgechatbot.dto.ChatResponse;
import com.example.knowledgechatbot.dto.UsageSummaryDto;
import com.example.knowledgechatbot.exception.BudgetExceededException;
import com.example.knowledgechatbot.exception.LlmServiceException;
import com.example.knowledgechatbot.exception.RateLimitExceededException;
import com.example.knowledgechatbot.model.ExecutionMode;
import com.example.knowledgechatbot.security.UserIdentityResolver;
import com.example.knowledgechatbot.service.ChatService;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.boot.test.mock.mockito.MockBean;
import org.springframework.context.annotation.Import;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;

import java.math.BigDecimal;
import java.util.List;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@WebMvcTest(ChatController.class)
@Import(UserIdentityResolver.class)
class ChatControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @MockBean
    private ChatService chatService;

    @Test
    void returnsChatAnswerWithSourcesAndUsage() throws Exception {
        ChatResponse response = new ChatResponse(
                "conv-1",
                "Eligible employees receive 24 working days of annual leave per calendar year.",
                List.of("Employee_Leave_Policy.txt"),
                ExecutionMode.OPTIMIZED,
                new UsageSummaryDto(500, 200, 50, 80, 580, new BigDecimal("0.010"), "INR", false)
        );
        when(chatService.processChat(any(), anyString(), anyString())).thenReturn(response);

        mockMvc.perform(post("/api/chat")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"message": "How many annual leave days do employees receive?"}
                                """))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.conversationId").value("conv-1"))
                .andExpect(jsonPath("$.sources[0]").value("Employee_Leave_Policy.txt"))
                .andExpect(jsonPath("$.usage.totalTokens").value(580));
    }

    @Test
    void returns400WhenMessageIsBlank() throws Exception {
        mockMvc.perform(post("/api/chat")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"message": "   "}
                                """))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value("INVALID_REQUEST"));
    }

    @Test
    void returns429WithRetryAfterWhenRateLimited() throws Exception {
        when(chatService.processChat(any(), anyString(), anyString()))
                .thenThrow(new RateLimitExceededException("Rate limit exceeded", 15));

        mockMvc.perform(post("/api/chat")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"message": "Leave policy?"}
                                """))
                .andExpect(status().isTooManyRequests())
                .andExpect(header().string("Retry-After", "15"))
                .andExpect(jsonPath("$.code").value("RATE_LIMIT_EXCEEDED"));
    }

    @Test
    void returns403WhenDailyBudgetExceeded() throws Exception {
        when(chatService.processChat(any(), anyString(), anyString()))
                .thenThrow(new BudgetExceededException("Daily budget reached"));

        mockMvc.perform(post("/api/chat")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"message": "Leave policy?"}
                                """))
                .andExpect(status().isForbidden())
                .andExpect(jsonPath("$.code").value("DAILY_BUDGET_EXCEEDED"));
    }

    @Test
    void returns503WhenLlmUnavailable() throws Exception {
        when(chatService.processChat(any(), anyString(), anyString()))
                .thenThrow(new LlmServiceException("Timeout", true));

        mockMvc.perform(post("/api/chat")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"message": "Leave policy?"}
                                """))
                .andExpect(status().isServiceUnavailable())
                .andExpect(jsonPath("$.code").value("LLM_UNAVAILABLE"));
    }
}
