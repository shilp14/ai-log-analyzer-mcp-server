package com.ai_log_analyzer_mcp_server.mcp.tools;

import com.ai_log_analyzer_mcp_server.model.LogEntry;
import com.ai_log_analyzer_mcp_server.model.LogSearchRequest;
import com.ai_log_analyzer_mcp_server.service.LogSearchService;
import org.springframework.ai.mcp.annotation.McpTool;
import org.springframework.ai.mcp.annotation.McpToolParam;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.stereotype.Component;

import java.time.Instant;
import java.time.format.DateTimeParseException;
import java.util.List;

@Component
public class LogSearchTool {

    private final LogSearchService logSearchService;

     public LogSearchTool(LogSearchService logSearchService){
         this.logSearchService = logSearchService;
     }

    @PreAuthorize("""
    hasAnyRole('LOG_SEARCH', 'AI_ADMIN', 'MCP_SERVICE')
    """)
    @McpTool(
            name = "search_logs",
            description = """
            Search application logs in Loki.
            Supports filtering by service name, severity level,
            trace ID and time range.
            Returns matching log entries.
            """
    )
    public List<LogEntry> searchLogs(

            @McpToolParam(
                    description = "Application service name, e.g. ai-service",
                    required = true
            )
            String service,

            @McpToolParam(
                    description = "Log severity: ERROR, WARN, INFO, DEBUG",
                    required = false
            )
            String level,

            @McpToolParam(
                    description = "Optional distributed trace ID",
                    required = false
            )
            String traceId,

            @McpToolParam(
                    description = "Start timestamp in ISO-8601 UTC format",
                    required = true
            )
            String start,

            @McpToolParam(
                    description = "End timestamp in ISO-8601 UTC format",
                    required = true
            )
            String end,

            @McpToolParam(
                    description = "Maximum number of results, default 100, max 500",
                    required = false
            )
            Integer limit
    ) {

        try {
            LogSearchRequest request = new LogSearchRequest(
                    service,
                    level,
                    traceId,
                    Instant.parse(start),
                    Instant.parse(end),
                    limit
            );

            return logSearchService.search(request);

        } catch (DateTimeParseException ex) {
            throw new IllegalArgumentException(
                    "Invalid timestamp. Expected ISO-8601 format.", ex
            );
        }
    }
}

