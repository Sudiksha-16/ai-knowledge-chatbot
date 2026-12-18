package com.example.knowledgechatbot.integration;

import com.example.knowledgechatbot.dto.ExperimentResponse;
import com.example.knowledgechatbot.dto.IngestionResponse;
import com.example.knowledgechatbot.service.DocumentIngestionService;
import com.example.knowledgechatbot.service.ExperimentService;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.condition.EnabledIfEnvironmentVariable;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * Optional end-to-end integration test requiring live MongoDB Atlas + Vector Search index + OpenAI API key.
 * Excluded from default `mvn test` via surefire `<excludedGroups>integration</excludedGroups>`.
 * Run manually with: `mvn test -Dgroups=integration`
 */
@Tag("integration")
@SpringBootTest
@EnabledIfEnvironmentVariable(named = "MONGODB_URI", matches = ".+")
@EnabledIfEnvironmentVariable(named = "OPENAI_API_KEY", matches = ".+")
class MongoAtlasVectorIntegrationTest {

    @Autowired
    private DocumentIngestionService ingestionService;

    @Autowired
    private ExperimentService experimentService;

    @Test
    void ingestsKnowledgeBaseAndRunsBaselineVsOptimizedExperiment() {
        IngestionResponse ingestion = ingestionService.ingestKnowledgeBase();
        assertThat(ingestion.errors()).isEmpty();
        assertThat(ingestion.documentsProcessed() + ingestion.documentsSkipped()).isEqualTo(7);

        ExperimentResponse experiment = experimentService.runComparison("integration-eval-user", "integration-eval-user");
        assertThat(experiment.questionsEvaluated()).isEqualTo(5);
        assertThat(experiment.optimized().averageTotalTokens())
                .isLessThanOrEqualTo(experiment.baseline().averageTotalTokens());
    }
}
