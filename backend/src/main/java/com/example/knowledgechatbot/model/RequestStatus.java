package com.example.knowledgechatbot.model;

public enum RequestStatus {
    SUCCESS,
    BLOCKED_RATE_LIMIT,
    BLOCKED_BUDGET,
    FAILED_VALIDATION,
    FAILED_LLM
}
