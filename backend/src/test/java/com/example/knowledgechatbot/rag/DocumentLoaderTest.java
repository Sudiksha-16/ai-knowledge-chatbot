package com.example.knowledgechatbot.rag;

import com.example.knowledgechatbot.config.AiProperties;
import com.example.knowledgechatbot.model.LoadedDocument;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

class DocumentLoaderTest {

    @Test
    void loadsAllSevenPolicyDocumentsWithHashes() {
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

        DocumentLoader loader = new DocumentLoader(properties);
        List<LoadedDocument> documents = loader.loadDocuments();

        assertThat(documents).hasSize(7);
        assertThat(documents).extracting(LoadedDocument::filename)
                .containsExactlyInAnyOrder(
                        "Employee_Benefits_Policy.txt",
                        "Employee_Expense_Policy.txt",
                        "IT_Support_Policy.txt",
                        "Employee_Leave_Policy.txt",
                        "Security_Awareness_Policy.txt",
                        "Business_Travel_Policy.txt",
                        "Work_From_Home_Policy.txt"
                );
        assertThat(documents).allSatisfy(doc -> {
            assertThat(doc.content()).isNotBlank();
            assertThat(doc.contentHash()).hasSize(64);
        });
    }
}
