package com.ai_log_analyzer_mcp_server;

import com.ai_log_analyzer_mcp_server.mcp.tools.LogSearchTool;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.security.authorization.AuthorizationDeniedException;
import org.springframework.security.test.context.support.WithMockUser;

import java.nio.file.AccessDeniedException;

import static org.junit.jupiter.api.Assertions.assertThrows;

@SpringBootTest
public class LogSearchAuthorizationTest {

    @Autowired
    private LogSearchTool logSearchTool;

    @Test
    @WithMockUser(roles = "AI_ANALYST")
    void analystCanSearchLogs() {
        // Invoke with valid arguments.
        // Verify the service is called.
    }

    @Test
    @WithMockUser(roles = "UNAUTHORIZED")
    void unauthorizedUserCannotSearchLogs() {

        assertThrows(
                AuthorizationDeniedException.class,
                () -> logSearchTool.searchLogs(
                        "ai-service",
                        "ERROR",
                        null,
                        "2026-12-18T09:00:00Z",
                        "2026-12-18T10:00:00Z",
                        100
                )
        );
    }
}
