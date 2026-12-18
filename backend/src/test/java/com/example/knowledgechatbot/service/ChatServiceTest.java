package com.example.knowledgechatbot.service;

import com.example.knowledgechatbot.config.AiProperties;
import com.example.knowledgechatbot.dto.ChatRequest;
import com.example.knowledgechatbot.dto.ChatResponse;
import com.example.knowledgechatbot.entity.Conversation;
import com.example.knowledgechatbot.exception.BudgetExceededException;
import com.example.knowledgechatbot.memory.ConversationMemoryService;
import com.example.knowledgechatbot.model.BuiltPrompt;
import com.example.knowledgechatbot.model.ExecutionMode;
import com.example.knowledgechatbot.model.LlmCompletionResult;
import com.example.knowledgechatbot.model.MemoryContext;
import com.example.knowledgechatbot.model.RetrievedChunk;
import com.example.knowledgechatbot.rag.PromptBuilder;
import com.example.knowledgechatbot.rag.RetrievalService;
import com.example.knowledgechatbot.usage.BudgetService;
import com.example.knowledgechatbot.usage.CostCalculationService;
import com.example.knowledgechatbot.usage.RateLimitService;
import com.example.knowledgechatbot.usage.TokenTrackingService;
import com.example.knowledgechatbot.usage.UsageService;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.math.BigDecimal;
import java.util.List;
import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyInt;
import static org.mockito.ArgumentMatchers.anyList;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class ChatServiceTest {

    @Mock
    private RateLimitService rateLimitService;
    @Mock
    private BudgetService budgetService;
    @Mock
    private ConversationService conversationService;
    @Mock
    private ConversationMemoryService conversationMemoryService;
    @Mock
    private RetrievalService retrievalService;
    @Mock
    private LLMService llmService;
    @Mock
    private UsageService usageService;

    @Test
    void doesNotCallLlmWhenDailyBudgetBlocked() {
        AiProperties properties = new AiProperties();
        TokenTrackingService tokenTrackingService = new TokenTrackingService(properties);
        PromptBuilder promptBuilder = new PromptBuilder(tokenTrackingService, properties);
        CostCalculationService costService = new CostCalculationService(properties);

        ChatService chatService = new ChatService(
                rateLimitService, budgetService, conversationService, conversationMemoryService,
                retrievalService, promptBuilder, llmService, tokenTrackingService, costService,
                usageService, properties
        );

        Conversation conversation = new Conversation();
        conversation.setId("conv-1");
        conversation.setUserId("demo-user");

        when(retrievalService.normalizeQuestion(any())).thenReturn("How many annual leave days?");
        when(conversationService.getOrCreateConversation(any(), eq("demo-user"), any())).thenReturn(conversation);
        when(conversationMemoryService.loadMemoryContext(conversation, ExecutionMode.OPTIMIZED))
                .thenReturn(MemoryContext.empty());
        when(retrievalService.retrieveRelevantContext(any(), any(), eq(ExecutionMode.OPTIMIZED), anyInt()))
                .thenReturn(List.of());
        doThrow(new BudgetExceededException(BudgetService.BUDGET_EXCEEDED_MESSAGE))
                .when(budgetService).validatePreflightBudget(eq("demo-user"), anyInt(), anyInt(), eq(ExecutionMode.OPTIMIZED), eq("conv-1"));

        assertThatThrownBy(() -> chatService.processChat(
                new ChatRequest("demo-user", "conv-1", "How many annual leave days?", ExecutionMode.OPTIMIZED),
                "demo-user",
                "ip:127.0.0.1"
        )).isInstanceOf(BudgetExceededException.class);

        verify(llmService, never()).generateResponse(anyList(), anyInt());
    }

    @Test
    void enforcesOutputLimitAndTracksProviderReportedTokensWithoutDoubleCounting() {
        AiProperties properties = new AiProperties();
        properties.setMaxOutputTokens(500);
        properties.getPricing().setInputCostPer1kTokens(new BigDecimal("0.01"));
        properties.getPricing().setOutputCostPer1kTokens(new BigDecimal("0.02"));
        properties.getPricing().setCurrency("INR");

        TokenTrackingService tokenTrackingService = new TokenTrackingService(properties);
        PromptBuilder promptBuilder = new PromptBuilder(tokenTrackingService, properties);
        CostCalculationService costService = new CostCalculationService(properties);

        ChatService chatService = new ChatService(
                rateLimitService, budgetService, conversationService, conversationMemoryService,
                retrievalService, promptBuilder, llmService, tokenTrackingService, costService,
                usageService, properties
        );

        Conversation conversation = new Conversation();
        conversation.setId("conv-2");
        conversation.setUserId("demo-user");

        when(retrievalService.normalizeQuestion(any())).thenReturn("How many annual leave days?");
        when(conversationService.getOrCreateConversation(any(), eq("demo-user"), any())).thenReturn(conversation);
        when(conversationMemoryService.loadMemoryContext(conversation, ExecutionMode.OPTIMIZED))
                .thenReturn(MemoryContext.empty());
        when(retrievalService.retrieveRelevantContext(any(), any(), eq(ExecutionMode.OPTIMIZED), anyInt()))
                .thenReturn(List.of(new RetrievedChunk(
                        "c1", "Employee_Leave_Policy.txt", 0,
                        "Eligible employees receive 24 working days of annual leave per calendar year.",
                        15, 0.92, Map.of()
                )));
        when(llmService.generateResponse(anyList(), eq(500)))
                .thenReturn(new LlmCompletionResult(
                        "Eligible employees receive 24 working days of annual leave per calendar year.",
                        400, 30, 430, true
                ));

        ChatResponse response = chatService.processChat(
                new ChatRequest("demo-user", "conv-2", "How many annual leave days?", ExecutionMode.OPTIMIZED),
                "demo-user",
                "ip:127.0.0.1"
        );

        assertThat(response.sources()).containsExactly("Employee_Leave_Policy.txt");
        assertThat(response.usage().inputTokens()).isEqualTo(400);
        assertThat(response.usage().outputTokens()).isEqualTo(30);
        assertThat(response.usage().totalTokens()).isEqualTo(430);
        assertThat(response.usage().contextTokens()).isGreaterThan(0);
        assertThat(response.usage().estimated()).isFalse();
        verify(budgetService).recordActualDailyUsage(eq("demo-user"), eq(400), eq(30), eq(430), any());
    }
}
