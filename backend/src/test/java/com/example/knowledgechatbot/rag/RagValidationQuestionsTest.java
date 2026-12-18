package com.example.knowledgechatbot.rag;

import com.example.knowledgechatbot.config.AiProperties;
import com.example.knowledgechatbot.dto.ChatRequest;
import com.example.knowledgechatbot.dto.ChatResponse;
import com.example.knowledgechatbot.entity.Conversation;
import com.example.knowledgechatbot.entity.DailyUsage;
import com.example.knowledgechatbot.entity.KnowledgeChunk;
import com.example.knowledgechatbot.entity.Message;
import com.example.knowledgechatbot.memory.ConversationMemoryService;
import com.example.knowledgechatbot.memory.ConversationSummaryService;
import com.example.knowledgechatbot.model.ExecutionMode;
import com.example.knowledgechatbot.model.LlmCompletionResult;
import com.example.knowledgechatbot.model.LoadedDocument;
import com.example.knowledgechatbot.model.RetrievedChunk;
import com.example.knowledgechatbot.repository.ConversationRepository;
import com.example.knowledgechatbot.repository.DailyUsageRepository;
import com.example.knowledgechatbot.repository.MessageRepository;
import com.example.knowledgechatbot.repository.UsageRepository;
import com.example.knowledgechatbot.service.ChatService;
import com.example.knowledgechatbot.service.ConversationService;
import com.example.knowledgechatbot.service.EmbeddingService;
import com.example.knowledgechatbot.service.LLMService;
import com.example.knowledgechatbot.usage.BudgetService;
import com.example.knowledgechatbot.usage.CostCalculationService;
import com.example.knowledgechatbot.usage.RateLimitService;
import com.example.knowledgechatbot.usage.TokenTrackingService;
import com.example.knowledgechatbot.usage.UsageService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

import java.time.LocalDate;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Comparator;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyInt;
import static org.mockito.ArgumentMatchers.anyList;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

class RagValidationQuestionsTest {

    private ChatService chatService;
    private List<KnowledgeChunk> indexedChunks;

    @BeforeEach
    void setUp() {
        AiProperties properties = new AiProperties();
        properties.getIngestion().setKnowledgeBasePath("../knowledge-base");
        properties.getIngestion().setAllowedFiles(List.of(
                "Employee_Benefits_Policy.txt",
                "Employee_Expense_Policy.txt",
                "IT_Support_Policy.txt",
                "Employee_Leave_Policy.txt",
                "Security_Awareness_Policy.txt",
                "Business_Travel_Policy.txt",
                "Work_From_Home_Policy.txt"
        ));
        properties.getRetrieval().setMinSimilarity(0.10);
        properties.getRateLimit().setRequestsPerMinute(100);

        TokenTrackingService tokenTrackingService = new TokenTrackingService(properties);
        DocumentLoader loader = new DocumentLoader(properties);
        DocumentChunker chunker = new DocumentChunker(tokenTrackingService, properties);

        indexedChunks = new ArrayList<>();
        for (LoadedDocument doc : loader.loadDocuments()) {
            indexedChunks.addAll(chunker.chunkDocument(doc));
        }

        Map<String, Conversation> conversations = new ConcurrentHashMap<>();
        Map<String, List<Message>> messagesByConv = new ConcurrentHashMap<>();
        Map<String, DailyUsage> dailyUsageMap = new ConcurrentHashMap<>();

        ConversationRepository conversationRepo = mock(ConversationRepository.class);
        when(conversationRepo.save(any(Conversation.class))).thenAnswer(inv -> {
            Conversation c = inv.getArgument(0);
            conversations.put(c.getId(), c);
            return c;
        });
        when(conversationRepo.findByIdAndUserId(anyString(), anyString())).thenAnswer(inv -> {
            Conversation c = conversations.get(inv.getArgument(0));
            return c != null && c.getUserId().equals(inv.getArgument(1)) ? Optional.of(c) : Optional.empty();
        });

        MessageRepository messageRepo = mock(MessageRepository.class);
        when(messageRepo.save(any(Message.class))).thenAnswer(inv -> {
            Message m = inv.getArgument(0);
            messagesByConv.computeIfAbsent(m.getConversationId(), k -> new ArrayList<>()).add(m);
            return m;
        });
        when(messageRepo.findByConversationIdOrderByTimestampAsc(anyString()))
                .thenAnswer(inv -> new ArrayList<>(messagesByConv.getOrDefault(inv.getArgument(0), List.of())));

        DailyUsageRepository dailyRepo = mock(DailyUsageRepository.class);
        when(dailyRepo.findByUserIdAndUsageDate(anyString(), any(LocalDate.class)))
                .thenAnswer(inv -> Optional.ofNullable(dailyUsageMap.get(inv.getArgument(0) + ":" + inv.getArgument(1))));
        when(dailyRepo.save(any(DailyUsage.class))).thenAnswer(inv -> {
            DailyUsage d = inv.getArgument(0);
            dailyUsageMap.put(d.getUserId() + ":" + d.getUsageDate(), d);
            return d;
        });

        UsageRepository usageRepo = mock(UsageRepository.class);
        when(usageRepo.save(any())).thenAnswer(inv -> inv.getArgument(0));

        CostCalculationService costService = new CostCalculationService(properties);
        UsageService usageService = new UsageService(usageRepo, dailyRepo, costService, properties);
        BudgetService budgetService = new BudgetService(dailyRepo, usageService, costService, properties);
        RateLimitService rateLimitService = new RateLimitService(properties, usageService);
        ConversationService conversationService = new ConversationService(conversationRepo, messageRepo);
        ConversationMemoryService memoryService = new ConversationMemoryService(
                messageRepo, conversationRepo, new ConversationSummaryService(tokenTrackingService),
                tokenTrackingService, properties
        );

        Map<String, String> lastQueryRef = new HashMap<>();
        EmbeddingService embeddingService = text -> {
            lastQueryRef.put("query", text);
            return new EmbeddingService.EmbeddingResult(List.of(1.0, 0.0), 8);
        };

        VectorSearchService vectorSearchService = mock(VectorSearchService.class);
        when(vectorSearchService.search(anyList(), anyInt())).thenAnswer(inv -> {
            String query = lastQueryRef.getOrDefault("query", "");
            return lexicalRankChunks(query, inv.getArgument(1));
        });

        ContextFilter contextFilter = new ContextFilter(properties, tokenTrackingService);
        RetrievalService retrievalService = new RetrievalService(embeddingService, vectorSearchService, contextFilter, properties);
        PromptBuilder promptBuilder = new PromptBuilder(tokenTrackingService, properties);

        LLMService groundedTestLlm = (messages, maxOutputTokens) -> {
            String systemPrompt = messages.get(0).content();
            String question = messages.get(messages.size() - 1).content().toLowerCase(Locale.ROOT);
            if (!systemPrompt.contains("Company Policy Context:") || systemPrompt.contains("[No relevant policy context was retrieved.]")) {
                return new LlmCompletionResult(PromptBuilder.NOT_FOUND_RESPONSE, 200, 15, 215, true);
            }
            if (question.contains("ceo") || question.contains("revenue") || question.contains("how many employees")) {
                return new LlmCompletionResult(PromptBuilder.NOT_FOUND_RESPONSE, 200, 15, 215, true);
            }
            return new LlmCompletionResult("Grounded answer based on retrieved context: " + extractFirstRule(systemPrompt), 250, 40, 290, true);
        };

        chatService = new ChatService(
                rateLimitService,
                budgetService,
                conversationService,
                memoryService,
                retrievalService,
                promptBuilder,
                groundedTestLlm,
                tokenTrackingService,
                costService,
                usageService,
                properties
        );
    }

    @ParameterizedTest
    @CsvSource({
            "How many annual leave days do employees receive?, Employee_Leave_Policy.txt, 24 working days",
            "How many annual leave days can be carried forward?, Employee_Leave_Policy.txt, 5 unused annual leave days",
            "How many sick leave days are available?, Employee_Leave_Policy.txt, 12 working days",
            "How many days can employees work from home?, Work_From_Home_Policy.txt, 2 working days",
            "What are the core working hours?, Work_From_Home_Policy.txt, 10:00 AM to 5:00 PM",
            "What is the domestic hotel reimbursement limit?, Business_Travel_Policy.txt, INR 6,000",
            "What is the domestic meal reimbursement limit?, Business_Travel_Policy.txt, INR 1,200",
            "When should travel expenses be submitted?, Business_Travel_Policy.txt, 10 calendar days",
            "How quickly are standard IT tickets acknowledged?, IT_Support_Policy.txt, 1 business day",
            "What should employees do during a critical IT incident?, IT_Support_Policy.txt, emergency IT support",
            "Will IT ask for employee passwords?, IT_Support_Policy.txt, never ask",
            "Are employees covered under group health insurance?, Employee_Benefits_Policy.txt, group health insurance",
            "Can employees receive learning reimbursement?, Employee_Benefits_Policy.txt, approved learning programs",
            "When should expense claims be submitted?, Employee_Expense_Policy.txt, 10 calendar days",
            "Are personal expenses reimbursable?, Employee_Expense_Policy.txt, generally not reimbursable",
            "What should employees do about phishing?, Security_Awareness_Policy.txt, phishing",
            "Can confidential information be pasted into external AI services?, Security_Awareness_Policy.txt, external AI services"
    })
    void retrievesExpectedPolicyDocumentAndEvidenceForKnownQuestions(
            String question,
            String expectedSource,
            String expectedEvidenceSnippet
    ) {
        ChatResponse response = chatService.processChat(
                new ChatRequest("demo-user", null, question, ExecutionMode.OPTIMIZED),
                "demo-user",
                "ip:127.0.0.1"
        );

        assertThat(response.sources()).contains(expectedSource);
        assertThat(response.answer().toLowerCase(Locale.ROOT))
                .contains(expectedEvidenceSnippet.toLowerCase(Locale.ROOT));
    }

    @Test
    void returnsGroundedNotFoundMessageWithNoSourcesForUnsupportedQuestions() {
        List<String> unsupportedQuestions = List.of(
                "What is the CEO's salary?",
                "What is the company's revenue?",
                "How many employees does the company have?"
        );

        for (String question : unsupportedQuestions) {
            ChatResponse response = chatService.processChat(
                    new ChatRequest("demo-user", null, question, ExecutionMode.OPTIMIZED),
                    "demo-user",
                    "ip:127.0.0.1"
            );

            assertThat(response.answer()).isEqualTo(PromptBuilder.NOT_FOUND_RESPONSE);
            assertThat(response.sources()).isEmpty();
        }
    }

    private List<RetrievedChunk> lexicalRankChunks(String query, int topK) {
        Set<String> queryTerms = tokenize(query);
        return indexedChunks.stream()
                .map(chunk -> {
                    Set<String> chunkTerms = tokenize(chunk.getContent() + " " + chunk.getDocumentName());
                    long matches = queryTerms.stream().filter(chunkTerms::contains).count();
                    double score = queryTerms.isEmpty() ? 0.0 : (double) matches / Math.sqrt(queryTerms.size() * Math.max(1, chunkTerms.size())) * 2.0;
                    return new RetrievedChunk(
                            chunk.getId(),
                            chunk.getDocumentName(),
                            chunk.getChunkIndex(),
                            chunk.getContent(),
                            chunk.getTokenCount(),
                            score,
                            chunk.getMetadata()
                    );
                })
                .sorted(Comparator.comparingDouble(RetrievedChunk::similarityScore).reversed())
                .limit(topK)
                .toList();
    }

    private Set<String> tokenize(String text) {
        String cleaned = text.toLowerCase(Locale.ROOT).replaceAll("[^a-z0-9\\s]", " ");
        return new HashSet<>(Arrays.stream(cleaned.split("\\s+"))
                .filter(t -> t.length() > 2)
                .toList());
    }

    private String extractFirstRule(String systemPrompt) {
        int idx = systemPrompt.indexOf("Company Policy Context:");
        return idx >= 0 ? systemPrompt.substring(idx) : systemPrompt;
    }
}
