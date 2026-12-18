package com.example.knowledgechatbot.controller;

import com.example.knowledgechatbot.dto.ExperimentResponse;
import com.example.knowledgechatbot.security.UserIdentityResolver;
import com.example.knowledgechatbot.service.ExperimentService;
import jakarta.servlet.http.HttpServletRequest;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/experiments")
public class ExperimentController {

    private final ExperimentService experimentService;
    private final UserIdentityResolver userIdentityResolver;

    public ExperimentController(ExperimentService experimentService, UserIdentityResolver userIdentityResolver) {
        this.experimentService = experimentService;
        this.userIdentityResolver = userIdentityResolver;
    }

    @PostMapping("/compare")
    public ResponseEntity<ExperimentResponse> compareModes(
            @RequestParam(required = false) String userId,
            HttpServletRequest request
    ) {
        String resolvedUser = userIdentityResolver.resolveUserId(userId, request);
        String rateLimitKey = userIdentityResolver.resolveRateLimitKey(resolvedUser, request);
        return ResponseEntity.ok(experimentService.runComparison(resolvedUser, rateLimitKey));
    }
}
