package com.ai_log_analyzer_mcp_server.model;

import java.time.Instant;
import java.util.Map;

public record LogEntry(
        Instant timestamp,
        String service,
        String level,
        String message,
        String traceId,
        String spanId,
        Map<String, String> labels
) {}
