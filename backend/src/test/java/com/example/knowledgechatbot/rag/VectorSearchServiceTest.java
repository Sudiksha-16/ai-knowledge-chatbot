package com.example.knowledgechatbot.rag;

import com.example.knowledgechatbot.config.AiProperties;
import com.example.knowledgechatbot.model.RetrievedChunk;
import com.mongodb.client.AggregateIterable;
import com.mongodb.client.MongoCollection;
import com.mongodb.client.MongoCursor;
import org.bson.Document;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.data.mongodb.core.MongoTemplate;

import java.util.List;
import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.anyList;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class VectorSearchServiceTest {

    @Mock
    private MongoTemplate mongoTemplate;
    @Mock
    private MongoCollection<Document> collection;
    @Mock
    private AggregateIterable<Document> aggregateIterable;
    @Mock
    private MongoCursor<Document> cursor;

    @Test
    @SuppressWarnings("unchecked")
    void executesAtlasVectorSearchPipelineAndMapsChunks() {
        AiProperties properties = new AiProperties();
        properties.setVectorIndexName("knowledge_chunks_vector_index");
        VectorSearchService service = new VectorSearchService(mongoTemplate, properties);

        Document doc = new Document("_id", "chunk-1")
                .append("documentName", "Employee_Leave_Policy.txt")
                .append("chunkIndex", 0)
                .append("content", "Eligible employees receive 24 working days of annual leave.")
                .append("tokenCount", 12)
                .append("metadata", Map.of("documentName", "Employee_Leave_Policy.txt"))
                .append("score", 0.94);

        when(mongoTemplate.getCollection("knowledge_chunks")).thenReturn(collection);
        when(collection.aggregate(anyList())).thenReturn(aggregateIterable);
        when(aggregateIterable.iterator()).thenReturn(cursor);
        when(cursor.hasNext()).thenReturn(true, false);
        when(cursor.next()).thenReturn(doc);

        List<RetrievedChunk> results = service.search(List.of(0.1, 0.2), 5);

        assertThat(results).hasSize(1);
        assertThat(results.get(0).documentName()).isEqualTo("Employee_Leave_Policy.txt");
        assertThat(results.get(0).similarityScore()).isEqualTo(0.94);

        ArgumentCaptor<List<Document>> pipelineCaptor = ArgumentCaptor.forClass(List.class);
        verify(collection).aggregate(pipelineCaptor.capture());
        List<Document> pipeline = pipelineCaptor.getValue();
        assertThat(pipeline).hasSize(2);
        Document vectorSearch = pipeline.get(0).get("$vectorSearch", Document.class);
        assertThat(vectorSearch.getString("index")).isEqualTo("knowledge_chunks_vector_index");
        assertThat(vectorSearch.getInteger("limit")).isEqualTo(5);
    }
}
