package com.example.knowledgechatbot.rag;

import com.example.knowledgechatbot.config.AiProperties;
import com.example.knowledgechatbot.model.LoadedDocument;
import com.example.knowledgechatbot.util.HashUtils;
import org.springframework.stereotype.Component;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.time.Instant;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.stream.Stream;

@Component
public class DocumentLoader {

    private final AiProperties aiProperties;

    public DocumentLoader(AiProperties aiProperties) {
        this.aiProperties = aiProperties;
    }

    public List<LoadedDocument> loadDocuments() {
        Path baseDir = resolveKnowledgeBaseDirectory();
        if (!Files.exists(baseDir) || !Files.isDirectory(baseDir)) {
            throw new IllegalStateException("Knowledge base directory does not exist: " + baseDir.toAbsolutePath());
        }

        Set<String> allowed = new HashSet<>(aiProperties.getIngestion().getAllowedFiles());
        List<LoadedDocument> documents = new ArrayList<>();

        try (Stream<Path> paths = Files.list(baseDir)) {
            List<Path> files = paths
                    .filter(Files::isRegularFile)
                    .filter(path -> path.getFileName().toString().toLowerCase().endsWith(".txt"))
                    .filter(path -> allowed.isEmpty() || allowed.contains(path.getFileName().toString()))
                    .sorted(Comparator.comparing(path -> path.getFileName().toString()))
                    .toList();

            if (files.isEmpty()) {
                throw new IllegalStateException("No policy .txt files found in: " + baseDir.toAbsolutePath());
            }

            for (Path file : files) {
                if (!Files.isReadable(file)) {
                    throw new IllegalStateException("Policy file is not readable: " + file.getFileName());
                }
                String content = Files.readString(file, StandardCharsets.UTF_8);
                if (content.isBlank()) {
                    throw new IllegalStateException("Policy file is empty: " + file.getFileName());
                }
                String normalized = content.replace("\r\n", "\n").trim();
                documents.add(new LoadedDocument(
                        file.getFileName().toString(),
                        normalized,
                        HashUtils.sha256(normalized),
                        Instant.now()
                ));
            }
        } catch (IOException ex) {
            throw new IllegalStateException("Failed to load knowledge base documents from " + baseDir, ex);
        }

        return documents;
    }

    private Path resolveKnowledgeBaseDirectory() {
        Path configured = Paths.get(aiProperties.getIngestion().getKnowledgeBasePath());
        if (Files.exists(configured) && Files.isDirectory(configured)) {
            return configured;
        }
        Path fallback = Paths.get("./knowledge-base");
        if (Files.exists(fallback) && Files.isDirectory(fallback)) {
            return fallback;
        }
        return configured;
    }
}
