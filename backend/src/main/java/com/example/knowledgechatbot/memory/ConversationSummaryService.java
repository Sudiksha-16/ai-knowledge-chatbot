package com.example.knowledgechatbot.memory;

import com.example.knowledgechatbot.entity.Message;
import com.example.knowledgechatbot.model.MessageRole;
import com.example.knowledgechatbot.usage.TokenTrackingService;
import org.springframework.stereotype.Service;

import java.util.List;

/**
 * Generates deterministic, hallucination-free rolling summaries of older conversation turns.
 * Preserves user topics, key assistant answers, and cited sources without inventing policy facts.
 */
@Service
public class ConversationSummaryService {

    private static final int MAX_SUMMARY_TOKENS = 350;

    private final TokenTrackingService tokenTrackingService;

    public ConversationSummaryService(TokenTrackingService tokenTrackingService) {
        this.tokenTrackingService = tokenTrackingService;
    }

    public String summarizeOlderMessages(List<Message> olderMessages) {
        if (olderMessages == null || olderMessages.isEmpty()) {
            return "";
        }

        StringBuilder sb = new StringBuilder("Earlier conversation summary:\n");
        for (Message msg : olderMessages) {
            String snippet = compactWhitespace(msg.getContent());
            if (snippet.length() > 160) {
                snippet = snippet.substring(0, 157) + "...";
            }
            if (msg.getRole() == MessageRole.USER) {
                sb.append("- User asked: ").append(snippet).append('\n');
            } else {
                sb.append("- Assistant answered: ").append(snippet);
                if (msg.getSources() != null && !msg.getSources().isEmpty()) {
                    sb.append(" [Sources: ").append(String.join(", ", msg.getSources())).append(']');
                }
                sb.append('\n');
            }
        }

        return tokenTrackingService.truncateToTokenLimit(sb.toString().trim(), MAX_SUMMARY_TOKENS);
    }

    private String compactWhitespace(String text) {
        if (text == null) {
            return "";
        }
        return text.trim().replaceAll("\\s+", " ");
    }
}
