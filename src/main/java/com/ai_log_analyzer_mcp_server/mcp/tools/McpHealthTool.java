package com.ai_log_analyzer_mcp_server.mcp.tools;

import org.springframework.ai.mcp.annotation.McpTool;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.stereotype.Component;

import java.util.Map;

@Component
public class McpHealthTool {

    @PreAuthorize("hasRole('LOG_SEARCH')")
     @McpTool(name ="mcp_health", description = "Check whether the AI Log Analyzer MCP server is operational")

      public Map<String, Object> checkMcpHealth() {

         return Map.of(
                 "status", "UP",
                 "service", "ai-log-analyzer-mcp-server",
                 "version", "1.0.0"
         );
     }
}
