package com.example.knowledgechatbot.usage;

import com.example.knowledgechatbot.config.AiProperties;
import com.example.knowledgechatbot.model.BuiltPrompt;
import com.knuddels.jtokkit.Encodings;
import com.knuddels.jtokkit.api.Encoding;
import com.knuddels.jtokkit.api.EncodingRegistry;
import com.knuddels.jtokkit.api.EncodingType;
import org.springframework.stereotype.Service;

import java.util.List;

@Service
public class TokenTrackingService {

    private static final int TOKENS_PER_MESSAGE_OVERHEAD = 4;
    private static final int REPLY_PRIMING_TOKENS = 2;

    private final Encoding encoding;

    public TokenTrackingService(AiProperties aiProperties) {
        EncodingRegistry registry = Encodings.newDefaultEncodingRegistry();
        String modelName = aiProperties.getModel();
        this.encoding = (modelName != null && !modelName.isBlank())
                ? registry.getEncodingForModel(modelName).orElseGet(() -> registry.getEncoding(EncodingType.CL100K_BASE))
                : registry.getEncoding(EncodingType.CL100K_BASE);
    }

    public int countTokens(String text) {
        if (text == null || text.isEmpty()) {
            return 0;
        }
        return encoding.countTokens(text);
    }

    public int countPromptMessagesTokens(List<BuiltPrompt.PromptMessage> messages) {
        if (messages == null || messages.isEmpty()) {
            return 0;
        }
        int total = REPLY_PRIMING_TOKENS;
        for (BuiltPrompt.PromptMessage message : messages) {
            total += TOKENS_PER_MESSAGE_OVERHEAD;
            total += countTokens(message.role());
            total += countTokens(message.content());
        }
        return total;
    }

    public String truncateToTokenLimit(String text, int maxTokens) {
        if (text == null || text.isEmpty() || maxTokens <= 0) {
            return "";
        }
        if (countTokens(text) <= maxTokens) {
            return text;
        }

        int low = 0;
        int high = text.length();
        int best = 0;
        while (low <= high) {
            int mid = (low + high) >>> 1;
            String candidate = text.substring(0, mid);
            if (countTokens(candidate) <= maxTokens) {
                best = mid;
                low = mid + 1;
            } else {
                high = mid - 1;
            }
        }

        String truncated = text.substring(0, best).trim();
        int lastSpace = truncated.lastIndexOf(' ');
        if (lastSpace > truncated.length() / 2) {
            truncated = truncated.substring(0, lastSpace).trim();
        }
        return truncated;
    }
}
