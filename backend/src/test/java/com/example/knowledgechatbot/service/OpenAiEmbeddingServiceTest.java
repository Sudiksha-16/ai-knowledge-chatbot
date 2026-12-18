package com.example.knowledgechatbot.service;

import com.example.knowledgechatbot.config.AiProperties;
import com.example.knowledgechatbot.exception.LlmServiceException;
import com.example.knowledgechatbot.usage.TokenTrackingService;
import org.junit.jupiter.api.Test;
import org.springframework.http.MediaType;
import org.springframework.test.web.client.MockRestServiceServer;
import org.springframework.web.client.RestClient;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.requestTo;
import static org.springframework.test.web.client.response.MockRestResponseCreators.withServerError;
import static org.springframework.test.web.client.response.MockRestResponseCreators.withSuccess;

class OpenAiEmbeddingServiceTest {

    @Test
    void parsesEmbeddingVectorAndUsageFromOpenAiResponse() {
        AiProperties properties = new AiProperties();
        properties.setApiKey("test-key");
        properties.setBaseUrl("https://api.openai.com/v1");

        RestClient.Builder builder = RestClient.builder().baseUrl(properties.getBaseUrl());
        MockRestServiceServer server = MockRestServiceServer.bindTo(builder).build();

        server.expect(requestTo("https://api.openai.com/v1/embeddings"))
                .andRespond(withSuccess("""
                        {
                          "data": [{"embedding": [0.11, 0.22, 0.33]}],
                          "usage": {"total_tokens": 9}
                        }
                        """, MediaType.APPLICATION_JSON));

        OpenAiEmbeddingService service = new OpenAiEmbeddingService(
                builder.build(),
                properties,
                new TokenTrackingService(properties)
        );

        EmbeddingService.EmbeddingResult result = service.generateEmbedding("annual leave days");

        assertThat(result.vector()).containsExactly(0.11, 0.22, 0.33);
        assertThat(result.tokensUsed()).isEqualTo(9);
        server.verify();
    }

    @Test
    void throwsServiceUnavailableOnUpstreamServerError() {
        AiProperties properties = new AiProperties();
        properties.setApiKey("test-key");
        properties.setBaseUrl("https://api.openai.com/v1");

        RestClient.Builder builder = RestClient.builder().baseUrl(properties.getBaseUrl());
        MockRestServiceServer server = MockRestServiceServer.bindTo(builder).build();

        server.expect(requestTo("https://api.openai.com/v1/embeddings"))
                .andRespond(withServerError());

        OpenAiEmbeddingService service = new OpenAiEmbeddingService(
                builder.build(),
                properties,
                new TokenTrackingService(properties)
        );

        assertThatThrownBy(() -> service.generateEmbedding("annual leave"))
                .isInstanceOf(LlmServiceException.class);
    }
}
