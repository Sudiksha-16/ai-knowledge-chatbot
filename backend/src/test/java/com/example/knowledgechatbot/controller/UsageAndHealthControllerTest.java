package com.example.knowledgechatbot.controller;

import com.example.knowledgechatbot.dto.UsageResponse;
import com.example.knowledgechatbot.repository.KnowledgeChunkRepository;
import com.example.knowledgechatbot.security.UserIdentityResolver;
import com.example.knowledgechatbot.usage.UsageService;
import org.bson.Document;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.boot.test.mock.mockito.MockBean;
import org.springframework.context.annotation.Import;
import org.springframework.data.mongodb.core.MongoTemplate;
import org.springframework.test.web.servlet.MockMvc;

import java.math.BigDecimal;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@WebMvcTest({UsageController.class, HealthController.class})
@Import(UserIdentityResolver.class)
class UsageAndHealthControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @MockBean
    private UsageService usageService;
    @MockBean
    private MongoTemplate mongoTemplate;
    @MockBean
    private KnowledgeChunkRepository knowledgeChunkRepository;

    @Test
    void returnsUsageAndHealthEndpoints() throws Exception {
        when(usageService.getUsageSummary(anyString())).thenReturn(new UsageResponse(
                10, 1, 4000, 1500, 500, 900, 4900,
                new BigDecimal("0.025"), "INR", 4900, 10000,
                new BigDecimal("0.025"), new BigDecimal("0.10")
        ));
        when(mongoTemplate.executeCommand(any(Document.class))).thenReturn(new Document("ok", 1.0));
        when(knowledgeChunkRepository.count()).thenReturn(7L);

        mockMvc.perform(get("/api/usage"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.requests").value(10))
                .andExpect(jsonPath("$.totalTokens").value(4900))
                .andExpect(jsonPath("$.currency").value("INR"));

        mockMvc.perform(get("/api/health"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("UP"))
                .andExpect(jsonPath("$.database").value("UP"))
                .andExpect(jsonPath("$.knowledgeBaseChunks").value(7));
    }
}
