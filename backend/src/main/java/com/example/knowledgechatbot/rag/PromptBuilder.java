
package com.example.knowledgechatbot.rag;

import com.example.knowledgechatbot.config.AiProperties;
import com.example.knowledgechatbot.entity.Message;
import com.example.knowledgechatbot.exception.TokenBudgetValidationException;
import com.example.knowledgechatbot.model.BuiltPrompt;
import com.example.knowledgechatbot.model.ExecutionMode;
import com.example.knowledgechatbot.model.MemoryContext;
import com.example.knowledgechatbot.model.MessageRole;
import com.example.knowledgechatbot.model.RetrievedChunk;
import com.example.knowledgechatbot.usage.TokenTrackingService;
import org.springframework.stereotype.Component;

import java.util.ArrayList;
import java.util.List;

@Component
public class PromptBuilder {

    public static final String NOT_FOUND_RESPONSE =
            "I could not find that information in the available knowledge base.";

    private static final String SYSTEM_INSTRUCTIONS = """
            You are an internal company knowledge assistant.

            You have two responsibilities:

            1. Answer questions about company policies using ONLY the
               supplied company policy context.
            2. Answer questions about the current conversation using
               the supplied conversation history and summary.

            CONVERSATION MEMORY RULES:
            - Use previous user and assistant messages to understand
              follow-up questions.
            - If the user asks what they previously asked, identify
              their previous question from conversation history.
            - If the user refers to something discussed earlier,
              use conversation history to understand the reference.
            - Do not invent previous messages or claim to remember
              information that is not in the supplied history.
            - Conversation history is for conversational context,
              not a source of company policy facts.
            - Answer conversation-related questions using history
              even when no policy context is retrieved.

            COMPANY POLICY RULES:
            - Answer employee policy questions using ONLY the
              supplied company policy context.
            - Do not use general knowledge to fill missing
              company policy information.
            - Do not invent policies, numerical values,
              employee entitlements, deadlines, benefits,
              salaries, revenue figures, headcounts,
              or approval procedures.
            - Preserve exact numerical values, limits,
              and applicable approval conditions stated
              in the context.
            - If the supplied context does not contain
              sufficient information to answer a policy
              question, respond with the exact sentence:
              "I could not find that information in the available knowledge base."
            - When answering from the context, reference
              the supporting source document filenames.
            - Do not fabricate citations.
            - If the user asks an unrelated question outside
              company policies or conversation history,
              explain that you are designed to answer questions
              using the available company policy knowledge base.
            """;

    private final TokenTrackingService tokenTrackingService;
    private final AiProperties aiProperties;

    public PromptBuilder(
            TokenTrackingService tokenTrackingService,
            AiProperties aiProperties
    ) {
        this.tokenTrackingService = tokenTrackingService;
        this.aiProperties = aiProperties;
    }

    public int estimateSystemAndQuestionOverhead(String userQuestion) {
        List<BuiltPrompt.PromptMessage> mandatory = List.of(
                new BuiltPrompt.PromptMessage("system", SYSTEM_INSTRUCTIONS),
                new BuiltPrompt.PromptMessage("user", userQuestion)
        );

        return tokenTrackingService.countPromptMessagesTokens(mandatory);
    }

    public BuiltPrompt buildPrompt(
            String userQuestion,
            List<RetrievedChunk> chunks,
            MemoryContext memoryContext,
            ExecutionMode mode
    ) {
        int maxInputTokens = mode == ExecutionMode.BASELINE
                ? aiProperties.getBaseline().getMaxInputTokens()
                : aiProperties.getMaxInputTokens();

        int mandatoryTokens =
                estimateSystemAndQuestionOverhead(userQuestion);

        if (mandatoryTokens > maxInputTokens) {
            throw new TokenBudgetValidationException(
                    "Question and required grounding instructions exceed "
                            + "the maximum input token limit of "
                            + maxInputTokens + " tokens."
            );
        }

        List<RetrievedChunk> workingChunks = new ArrayList<>(
                chunks != null ? chunks : List.of()
        );

        List<Message> workingHistory = new ArrayList<>(
                memoryContext != null
                        && memoryContext.recentMessages() != null
                        ? memoryContext.recentMessages()
                        : List.of()
        );

        String workingSummary =
                memoryContext != null
                        && memoryContext.summary() != null
                        ? memoryContext.summary()
                        : "";

        BuiltPrompt prompt = assemblePrompt(
                userQuestion,
                workingChunks,
                workingSummary,
                workingHistory
        );

        while (prompt.inputTokens() > maxInputTokens
                && !workingChunks.isEmpty()) {

            workingChunks.remove(workingChunks.size() - 1);

            prompt = assemblePrompt(
                    userQuestion,
                    workingChunks,
                    workingSummary,
                    workingHistory
            );
        }

        while (prompt.inputTokens() > maxInputTokens
                && !workingHistory.isEmpty()) {

            workingHistory.remove(0);

            prompt = assemblePrompt(
                    userQuestion,
                    workingChunks,
                    workingSummary,
                    workingHistory
            );
        }

        if (prompt.inputTokens() > maxInputTokens
                && !workingSummary.isEmpty()) {

            workingSummary = "";

            prompt = assemblePrompt(
                    userQuestion,
                    workingChunks,
                    workingSummary,
                    workingHistory
            );
        }

        if (prompt.inputTokens() > maxInputTokens) {
            throw new TokenBudgetValidationException(
                    "Prompt exceeds maximum configured input token budget ("
                            + maxInputTokens + ")."
            );
        }

        return prompt;
    }

    private BuiltPrompt assemblePrompt(
            String userQuestion,
            List<RetrievedChunk> chunks,
            String summary,
            List<Message> recentMessages
    ) {
        List<BuiltPrompt.PromptMessage> messages = new ArrayList<>();

        String contextBlock = formatContextBlock(chunks);

        int contextTokens =
                tokenTrackingService.countTokens(contextBlock);

        StringBuilder systemBuilder =
                new StringBuilder(SYSTEM_INSTRUCTIONS);

        if (!contextBlock.isBlank()) {
            systemBuilder.append(
                    "\n\nCompany Policy Context:\n"
            ).append(contextBlock);
        } else {
            systemBuilder.append(
                    "\n\nCompany Policy Context:\n"
                            + "[No relevant policy context was retrieved.]"
            );
        }

        messages.add(
                new BuiltPrompt.PromptMessage(
                        "system",
                        systemBuilder.toString()
                )
        );

        int historyTokens = 0;

        if (summary != null && !summary.isBlank()) {
            messages.add(
                    new BuiltPrompt.PromptMessage("system", summary)
            );

            historyTokens +=
                    tokenTrackingService.countTokens(summary);
        }

        for (Message msg : recentMessages) {

            String role = msg.getRole() == MessageRole.ASSISTANT
                    ? "assistant"
                    : "user";

            messages.add(
                    new BuiltPrompt.PromptMessage(
                            role,
                            msg.getContent()
                    )
            );

            historyTokens +=
                    tokenTrackingService.countTokens(msg.getContent()) + 4;
        }

        messages.add(
                new BuiltPrompt.PromptMessage("user", userQuestion)
        );

        int totalInputTokens =
                tokenTrackingService.countPromptMessagesTokens(messages);

        List<String> sources = chunks.stream()
                .map(RetrievedChunk::documentName)
                .distinct()
                .toList();

        return new BuiltPrompt(
                messages,
                sources,
                totalInputTokens,
                contextTokens,
                historyTokens
        );
    }

    private String formatContextBlock(List<RetrievedChunk> chunks) {

        if (chunks == null || chunks.isEmpty()) {
            return "";
        }

        StringBuilder sb = new StringBuilder();

        for (int i = 0; i < chunks.size(); i++) {

            RetrievedChunk chunk = chunks.get(i);

            if (i > 0) {
                sb.append("\n\n");
            }

            sb.append("[Source: ")
                    .append(chunk.documentName())
                    .append("]\n")
                    .append(chunk.content());
        }

        return sb.toString();
    }
}
