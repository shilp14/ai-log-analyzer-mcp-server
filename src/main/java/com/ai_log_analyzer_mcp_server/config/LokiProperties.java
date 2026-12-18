package com.ai_log_analyzer_mcp_server.config;

import org.springframework.boot.context.properties.ConfigurationProperties;

import java.time.Duration;

@ConfigurationProperties(prefix = "app.loki")
public record LokiProperties(String baseUrl, Duration queryTimeout, int maxResults) {
}
