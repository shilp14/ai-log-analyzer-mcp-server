package com.ai_log_analyzer_mcp_server.model;

import java.time.Instant;

public record LogSearchRequest(

        String service,

        String level,

        String traceId,

        Instant start,

        Instant end,

        Integer limit

) {
}
