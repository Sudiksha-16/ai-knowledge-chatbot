package com.example.knowledgechatbot.config;

import org.springframework.boot.context.properties.ConfigurationProperties;

import java.util.Arrays;
import java.util.List;

@ConfigurationProperties(prefix = "app.security")
public class SecurityProperties {

    private boolean trustUpstreamUserHeader = false;
    private String upstreamUserHeader = "X-Authenticated-User";
    private String demoUserId = "demo-user";
    private String corsAllowedOrigins = "http://localhost:5173,http://localhost:3000";

    public boolean isTrustUpstreamUserHeader() {
        return trustUpstreamUserHeader;
    }

    public void setTrustUpstreamUserHeader(boolean trustUpstreamUserHeader) {
        this.trustUpstreamUserHeader = trustUpstreamUserHeader;
    }

    public String getUpstreamUserHeader() {
        return upstreamUserHeader;
    }

    public void setUpstreamUserHeader(String upstreamUserHeader) {
        this.upstreamUserHeader = upstreamUserHeader;
    }

    public String getDemoUserId() {
        return demoUserId;
    }

    public void setDemoUserId(String demoUserId) {
        this.demoUserId = demoUserId;
    }

    public String getCorsAllowedOrigins() {
        return corsAllowedOrigins;
    }

    public void setCorsAllowedOrigins(String corsAllowedOrigins) {
        this.corsAllowedOrigins = corsAllowedOrigins;
    }

    public List<String> getCorsAllowedOriginList() {
        if (corsAllowedOrigins == null || corsAllowedOrigins.isBlank()) {
            return List.of("http://localhost:5173");
        }
        return Arrays.stream(corsAllowedOrigins.split(","))
                .map(String::trim)
                .filter(origin -> !origin.isEmpty())
                .toList();
    }
}
