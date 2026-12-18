package com.example.knowledgechatbot.controller;

import com.example.knowledgechatbot.dto.UsageResponse;
import com.example.knowledgechatbot.security.UserIdentityResolver;
import com.example.knowledgechatbot.usage.UsageService;
import jakarta.servlet.http.HttpServletRequest;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/usage")
public class UsageController {

    private final UsageService usageService;
    private final UserIdentityResolver userIdentityResolver;

    public UsageController(UsageService usageService, UserIdentityResolver userIdentityResolver) {
        this.usageService = usageService;
        this.userIdentityResolver = userIdentityResolver;
    }

    @GetMapping
    public ResponseEntity<UsageResponse> getUsage(
            @RequestParam(required = false) String userId,
            HttpServletRequest request
    ) {
        String resolvedUser = userIdentityResolver.resolveUserId(userId, request);
        return ResponseEntity.ok(usageService.getUsageSummary(resolvedUser));
    }
}
