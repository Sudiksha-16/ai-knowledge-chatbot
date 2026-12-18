package com.example.knowledgechatbot.service;

import com.example.knowledgechatbot.config.AiProperties;
import com.example.knowledgechatbot.exception.LlmServiceException;
import com.example.knowledgechatbot.model.BuiltPrompt;
import com.example.knowledgechatbot.model.LlmCompletionResult;
import com.fasterxml.jackson.databind.JsonNode;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.stereotype.Service;
import org.springframework.web.client.ResourceAccessException;
import org.springframework.web.client.RestClient;
import org.springframework.web.client.RestClientResponseException;

import java.util.List;
import java.util.Map;

@Service
public class OpenAiLLMService implements LLMService {

    private final RestClient openAiRestClient;
    private final AiProperties aiProperties;

    public OpenAiLLMService(RestClient openAiRestClient, AiProperties aiProperties) {
        this.openAiRestClient = openAiRestClient;
        this.aiProperties = aiProperties;
    }

    @Override
    public LlmCompletionResult generateResponse(List<BuiltPrompt.PromptMessage> messages, int maxOutputTokens) {
        String apiKey = aiProperties.getApiKey();
        if (apiKey == null || apiKey.isBlank()) {
            throw new LlmServiceException("OPENAI_API_KEY is not configured.", true);
        }

        List<Map<String, String>> payloadMessages = messages.stream()
                .map(msg -> Map.of("role", msg.role(), "content", msg.content()))
                .toList();

        Map<String, Object> body = Map.of(
                "model", aiProperties.getModel(),
                "messages", payloadMessages,
                "max_tokens", maxOutputTokens,
                "temperature", 0.0
        );

        try {
            JsonNode response = openAiRestClient.post()
                    .uri("/chat/completions")
                    .header(HttpHeaders.AUTHORIZATION, "Bearer " + apiKey)
                    .contentType(MediaType.APPLICATION_JSON)
                    .body(body)
                    .retrieve()
                    .body(JsonNode.class);

            if (response == null || !response.has("choices") || response.get("choices").isEmpty()) {
                throw new LlmServiceException("Empty response from OpenAI chat completions API.", false);
            }

            JsonNode contentNode = response.get("choices").get(0).path("message").path("content");
            String content = contentNode.isMissingNode() || contentNode.isNull() ? "" : contentNode.asText("").trim();
            if (content.isEmpty()) {
                throw new LlmServiceException("OpenAI returned an empty completion content.", false);
            }

            JsonNode usageNode = response.path("usage");
            boolean providerReported = !usageNode.isMissingNode() && usageNode.has("prompt_tokens");
            int promptTokens = usageNode.path("prompt_tokens").asInt(0);
            int completionTokens = usageNode.path("completion_tokens").asInt(0);
            int totalTokens = usageNode.path("total_tokens").asInt(promptTokens + completionTokens);

            return new LlmCompletionResult(content, promptTokens, completionTokens, totalTokens, providerReported);
        } catch (RestClientResponseException ex) {
            boolean unavailable = ex.getStatusCode().is5xxServerError() || ex.getStatusCode().value() == 429;
            throw new LlmServiceException("OpenAI API returned status " + ex.getStatusCode().value(), ex, unavailable);
        } catch (ResourceAccessException ex) {
            throw new LlmServiceException("OpenAI API request timed out or failed to connect.", ex, true);
        }
    }
}
