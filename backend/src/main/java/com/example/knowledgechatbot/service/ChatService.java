package com.example.knowledgechatbot.service;

import com.example.knowledgechatbot.config.AiProperties;
import com.example.knowledgechatbot.dto.ChatRequest;
import com.example.knowledgechatbot.dto.ChatResponse;
import com.example.knowledgechatbot.dto.UsageSummaryDto;
import com.example.knowledgechatbot.entity.Conversation;
import com.example.knowledgechatbot.entity.Message;
import com.example.knowledgechatbot.exception.LlmServiceException;
import com.example.knowledgechatbot.memory.ConversationMemoryService;
import com.example.knowledgechatbot.model.BuiltPrompt;
import com.example.knowledgechatbot.model.ExecutionMode;
import com.example.knowledgechatbot.model.LlmCompletionResult;
import com.example.knowledgechatbot.model.MemoryContext;
import com.example.knowledgechatbot.model.RequestStatus;
import com.example.knowledgechatbot.model.RetrievedChunk;
import com.example.knowledgechatbot.rag.PromptBuilder;
import com.example.knowledgechatbot.rag.RetrievalService;
import com.example.knowledgechatbot.usage.BudgetService;
import com.example.knowledgechatbot.usage.CostCalculationService;
import com.example.knowledgechatbot.usage.RateLimitService;
import com.example.knowledgechatbot.usage.TokenTrackingService;
import com.example.knowledgechatbot.usage.UsageService;
import org.springframework.stereotype.Service;

import java.math.BigDecimal;
import java.util.List;

@Service
public class ChatService {

    private final RateLimitService rateLimitService;
    private final BudgetService budgetService;
    private final ConversationService conversationService;
    private final ConversationMemoryService conversationMemoryService;
    private final RetrievalService retrievalService;
    private final PromptBuilder promptBuilder;
    private final LLMService llmService;
    private final TokenTrackingService tokenTrackingService;
    private final CostCalculationService costCalculationService;
    private final UsageService usageService;
    private final AiProperties aiProperties;

    public ChatService(
            RateLimitService rateLimitService,
            BudgetService budgetService,
            ConversationService conversationService,
            ConversationMemoryService conversationMemoryService,
            RetrievalService retrievalService,
            PromptBuilder promptBuilder,
            LLMService llmService,
            TokenTrackingService tokenTrackingService,
            CostCalculationService costCalculationService,
            UsageService usageService,
            AiProperties aiProperties
    ) {
        this.rateLimitService = rateLimitService;
        this.budgetService = budgetService;
        this.conversationService = conversationService;
        this.conversationMemoryService = conversationMemoryService;
        this.retrievalService = retrievalService;
        this.promptBuilder = promptBuilder;
        this.llmService = llmService;
        this.tokenTrackingService = tokenTrackingService;
        this.costCalculationService = costCalculationService;
        this.usageService = usageService;
        this.aiProperties = aiProperties;
    }

    public ChatResponse processChat(ChatRequest request, String userId, String rateLimitKey) {
        ExecutionMode mode = request.mode() != null ? request.mode() : ExecutionMode.OPTIMIZED;
        String normalizedQuestion = retrievalService.normalizeQuestion(request.message());
        if (normalizedQuestion.isBlank()) {
            throw new IllegalArgumentException("Message must not be blank.");
        }

        rateLimitService.checkRateLimit(rateLimitKey, userId, request.conversationId(), mode);

        Conversation conversation = conversationService.getOrCreateConversation(
                request.conversationId(),
                userId,
                normalizedQuestion
        );

        MemoryContext memoryContext = conversationMemoryService.loadMemoryContext(conversation, mode);

        int maxInputTokens = mode == ExecutionMode.BASELINE
                ? aiProperties.getBaseline().getMaxInputTokens()
                : aiProperties.getMaxInputTokens();
        int maxOutputTokens = mode == ExecutionMode.BASELINE
                ? aiProperties.getBaseline().getMaxOutputTokens()
                : aiProperties.getMaxOutputTokens();

        int mandatoryOverhead = promptBuilder.estimateSystemAndQuestionOverhead(normalizedQuestion);
        int availableContextBudget = Math.max(0, maxInputTokens - mandatoryOverhead - memoryContext.totalHistoryTokens());

        List<RetrievedChunk> chunks = retrievalService.retrieveRelevantContext(
                normalizedQuestion,
                memoryContext,
                mode,
                availableContextBudget
        );

        BuiltPrompt builtPrompt = promptBuilder.buildPrompt(normalizedQuestion, chunks, memoryContext, mode);

        budgetService.validatePreflightBudget(
                userId,
                builtPrompt.inputTokens(),
                maxOutputTokens,
                mode,
                conversation.getId()
        );

        LlmCompletionResult llmResult;
        try {
            llmResult = llmService.generateResponse(builtPrompt.messages(), maxOutputTokens);
        } catch (LlmServiceException ex) {
            usageService.recordBlockedRequest(
                    userId,
                    conversation.getId(),
                    mode,
                    RequestStatus.FAILED_LLM,
                    ex.getMessage()
            );
            throw ex;
        }

        boolean estimated = !llmResult.providerReportedUsage();
        int inputTokens = (llmResult.providerReportedUsage() && llmResult.promptTokens() > 0)
                ? llmResult.promptTokens()
                : builtPrompt.inputTokens();
        int outputTokens = (llmResult.providerReportedUsage() && llmResult.completionTokens() > 0)
                ? llmResult.completionTokens()
                : tokenTrackingService.countTokens(llmResult.content());
        int totalTokens = inputTokens + outputTokens;

        BigDecimal estimatedCost = costCalculationService.calculateTotalChatCost(inputTokens, outputTokens);
        String currency = costCalculationService.getCurrency();

        List<String> sources = isNotFoundAnswer(llmResult.content())
                ? List.of()
                : builtPrompt.sourceFilenames();

        Message.MessageTokenUsage messageUsage = new Message.MessageTokenUsage();
        messageUsage.setInputTokens(inputTokens);
        messageUsage.setContextTokens(builtPrompt.contextTokens());
        messageUsage.setHistoryTokens(builtPrompt.historyTokens());
        messageUsage.setOutputTokens(outputTokens);
        messageUsage.setTotalTokens(totalTokens);
        messageUsage.setEstimatedCost(estimatedCost);
        messageUsage.setCurrency(currency);
        messageUsage.setEstimated(estimated);

        conversationService.saveUserMessage(conversation, normalizedQuestion);
        conversationService.saveAssistantMessage(conversation, llmResult.content(), sources, messageUsage);
        conversationMemoryService.updateSummaryIfNeeded(conversation);

        usageService.recordSuccessfulUsage(
                userId,
                conversation.getId(),
                inputTokens,
                builtPrompt.contextTokens(),
                builtPrompt.historyTokens(),
                outputTokens,
                totalTokens,
                estimatedCost,
                mode
        );
        budgetService.recordActualDailyUsage(userId, inputTokens, outputTokens, totalTokens, estimatedCost);

        return new ChatResponse(
                conversation.getId(),
                llmResult.content(),
                sources,
                mode,
                new UsageSummaryDto(
                        inputTokens,
                        builtPrompt.contextTokens(),
                        builtPrompt.historyTokens(),
                        outputTokens,
                        totalTokens,
                        estimatedCost,
                        currency,
                        estimated
                )
        );
    }

    private boolean isNotFoundAnswer(String answer) {
        if (answer == null) {
            return true;
        }
        return answer.trim().equalsIgnoreCase(PromptBuilder.NOT_FOUND_RESPONSE)
                || answer.contains(PromptBuilder.NOT_FOUND_RESPONSE);
    }
}
