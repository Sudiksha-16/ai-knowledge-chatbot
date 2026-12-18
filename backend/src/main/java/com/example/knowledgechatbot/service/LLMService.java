package com.example.knowledgechatbot.service;

import com.example.knowledgechatbot.model.BuiltPrompt;
import com.example.knowledgechatbot.model.LlmCompletionResult;

import java.util.List;

public interface LLMService {

    LlmCompletionResult generateResponse(List<BuiltPrompt.PromptMessage> messages, int maxOutputTokens);
}
