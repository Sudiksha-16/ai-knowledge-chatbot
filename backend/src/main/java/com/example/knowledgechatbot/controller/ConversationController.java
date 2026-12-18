package com.example.knowledgechatbot.controller;

import com.example.knowledgechatbot.dto.ConversationDetailResponse;
import com.example.knowledgechatbot.dto.ConversationResponse;
import com.example.knowledgechatbot.security.UserIdentityResolver;
import com.example.knowledgechatbot.service.ConversationService;
import jakarta.servlet.http.HttpServletRequest;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/conversations")
public class ConversationController {

    private final ConversationService conversationService;
    private final UserIdentityResolver userIdentityResolver;

    public ConversationController(
            ConversationService conversationService,
            UserIdentityResolver userIdentityResolver
    ) {
        this.conversationService = conversationService;
        this.userIdentityResolver = userIdentityResolver;
    }

    @PostMapping
    public ResponseEntity<ConversationResponse> createConversation(
            @RequestParam(required = false) String userId,
            HttpServletRequest request
    ) {
        String resolvedUser = userIdentityResolver.resolveUserId(userId, request);
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(conversationService.createConversation(resolvedUser));
    }

    @GetMapping
    public ResponseEntity<List<ConversationResponse>> listConversations(
            @RequestParam(required = false) String userId,
            HttpServletRequest request
    ) {
        String resolvedUser = userIdentityResolver.resolveUserId(userId, request);
        return ResponseEntity.ok(conversationService.listConversations(resolvedUser));
    }

    @GetMapping("/{id}")
    public ResponseEntity<ConversationDetailResponse> getConversation(
            @PathVariable String id,
            @RequestParam(required = false) String userId,
            HttpServletRequest request
    ) {
        String resolvedUser = userIdentityResolver.resolveUserId(userId, request);
        return ResponseEntity.ok(conversationService.getConversationDetails(id, resolvedUser));
    }

    @DeleteMapping("/{id}")
    public ResponseEntity<Map<String, String>> deleteConversation(
            @PathVariable String id,
            @RequestParam(required = false) String userId,
            HttpServletRequest request
    ) {
        String resolvedUser = userIdentityResolver.resolveUserId(userId, request);
        conversationService.deleteConversation(id, resolvedUser);
        return ResponseEntity.ok(Map.of(
                "conversationId", id,
                "message", "Conversation cleared successfully."
        ));
    }
}
