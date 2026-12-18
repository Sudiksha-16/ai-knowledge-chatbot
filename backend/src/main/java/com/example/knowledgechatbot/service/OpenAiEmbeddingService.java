package com.example.knowledgechatbot.service;

import com.example.knowledgechatbot.config.AiProperties;
import com.example.knowledgechatbot.exception.LlmServiceException;
import com.example.knowledgechatbot.usage.TokenTrackingService;
import com.fasterxml.jackson.databind.JsonNode;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.stereotype.Service;
import org.springframework.web.client.ResourceAccessException;
import org.springframework.web.client.RestClient;
import org.springframework.web.client.RestClientResponseException;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;

@Service
public class OpenAiEmbeddingService implements EmbeddingService {

    private final RestClient openAiRestClient;
    private final AiProperties aiProperties;
    private final TokenTrackingService tokenTrackingService;

    public OpenAiEmbeddingService(
            RestClient openAiRestClient,
            AiProperties aiProperties,
            TokenTrackingService tokenTrackingService
    ) {
        this.openAiRestClient = openAiRestClient;
        this.aiProperties = aiProperties;
        this.tokenTrackingService = tokenTrackingService;
    }

    @Override
    public EmbeddingResult generateEmbedding(String text) {
        if (text == null || text.isBlank()) {
            throw new IllegalArgumentException("Text to embed must not be blank.");
        }
        String apiKey = aiProperties.getApiKey();
        if (apiKey == null || apiKey.isBlank()) {
            throw new LlmServiceException("OPENAI_API_KEY is not configured.", true);
        }

        Map<String, Object> body = Map.of(
                "model", aiProperties.getEmbeddingModel(),
                "input", text
        );

        try {
            JsonNode response = openAiRestClient.post()
                    .uri("/embeddings")
                    .header(HttpHeaders.AUTHORIZATION, "Bearer " + apiKey)
                    .contentType(MediaType.APPLICATION_JSON)
                    .body(body)
                    .retrieve()
                    .body(JsonNode.class);

            if (response == null || !response.has("data") || response.get("data").isEmpty()) {
                throw new LlmServiceException("Empty embedding response from OpenAI API.", false);
            }

            JsonNode vectorNode = response.get("data").get(0).path("embedding");
            if (!vectorNode.isArray() || vectorNode.isEmpty()) {
                throw new LlmServiceException("Invalid embedding vector returned by OpenAI API.", false);
            }

            List<Double> vector = new ArrayList<>(vectorNode.size());
            for (JsonNode val : vectorNode) {
                vector.add(val.asDouble());
            }

            int tokensUsed = response.path("usage").path("total_tokens")
                    .asInt(tokenTrackingService.countTokens(text));

            return new EmbeddingResult(vector, tokensUsed);
        } catch (RestClientResponseException ex) {
            boolean unavailable = ex.getStatusCode().is5xxServerError() || ex.getStatusCode().value() == 429;
            throw new LlmServiceException("OpenAI embedding API returned status " + ex.getStatusCode().value(), ex, unavailable);
        } catch (ResourceAccessException ex) {
            throw new LlmServiceException("OpenAI embedding API timed out or failed to connect.", ex, true);
        }
    }
}
