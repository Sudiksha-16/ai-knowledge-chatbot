package com.example.knowledgechatbot.model;

import java.time.Instant;

public record LoadedDocument(
        String filename,
        String content,
        String contentHash,
        Instant loadedAt
) {
}
