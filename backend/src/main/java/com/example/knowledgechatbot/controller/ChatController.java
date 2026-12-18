package com.example.knowledgechatbot.controller;

import com.example.knowledgechatbot.dto.ChatRequest;
import com.example.knowledgechatbot.dto.ChatResponse;
import com.example.knowledgechatbot.security.UserIdentityResolver;
import com.example.knowledgechatbot.service.ChatService;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.validation.Valid;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/chat")
public class ChatController {

    private final ChatService chatService;
    private final UserIdentityResolver userIdentityResolver;

    public ChatController(ChatService chatService, UserIdentityResolver userIdentityResolver) {
        this.chatService = chatService;
        this.userIdentityResolver = userIdentityResolver;
    }

    @PostMapping
    public ResponseEntity<ChatResponse> chat(
            @Valid @RequestBody ChatRequest request,
            HttpServletRequest httpRequest
    ) {
        String userId = userIdentityResolver.resolveUserId(request.userId(), httpRequest);
        String rateLimitKey = userIdentityResolver.resolveRateLimitKey(userId, httpRequest);
        return ResponseEntity.ok(chatService.processChat(request, userId, rateLimitKey));
    }
}
