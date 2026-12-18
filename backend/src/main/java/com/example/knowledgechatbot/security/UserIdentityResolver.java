package com.example.knowledgechatbot.security;

import com.example.knowledgechatbot.config.SecurityProperties;
import jakarta.servlet.http.HttpServletRequest;
import org.springframework.stereotype.Component;

import java.security.Principal;

/**
 * Resolves the active user identity and rate-limit bucket key.
 *
 * Production deployments should inject an authenticated Principal or trusted upstream header.
 * For local demonstration, falls back to the configured demo user ID and client IP for rate limiting.
 */
@Component
public class UserIdentityResolver {

    private final SecurityProperties securityProperties;

    public UserIdentityResolver(SecurityProperties securityProperties) {
        this.securityProperties = securityProperties;
    }

    public String resolveUserId(String requestedUserId, HttpServletRequest request) {
        if (request != null) {
            Principal principal = request.getUserPrincipal();
            if (principal != null && principal.getName() != null && !principal.getName().isBlank()) {
                return sanitize(principal.getName());
            }

            if (securityProperties.isTrustUpstreamUserHeader()) {
                String headerUser = request.getHeader(securityProperties.getUpstreamUserHeader());
                if (headerUser != null && !headerUser.isBlank()) {
                    return sanitize(headerUser);
                }
            }
        }

        if (requestedUserId != null && !requestedUserId.isBlank()) {
            return sanitize(requestedUserId);
        }

        return securityProperties.getDemoUserId();
    }

    public String resolveRateLimitKey(String resolvedUserId, HttpServletRequest request) {
        if (resolvedUserId != null && !resolvedUserId.isBlank()
                && !resolvedUserId.equals(securityProperties.getDemoUserId())) {
            return "user:" + resolvedUserId;
        }
        if (request != null && request.getRemoteAddr() != null && !request.getRemoteAddr().isBlank()) {
            return "ip:" + request.getRemoteAddr();
        }
        return "user:" + securityProperties.getDemoUserId();
    }

    private String sanitize(String raw) {
        String trimmed = raw.trim();
        return trimmed.length() > 128 ? trimmed.substring(0, 128) : trimmed;
    }
}
