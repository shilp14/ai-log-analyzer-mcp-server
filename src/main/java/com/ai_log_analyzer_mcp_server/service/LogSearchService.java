package com.ai_log_analyzer_mcp_server.service;

import com.ai_log_analyzer_mcp_server.client.LokiClient;
import com.ai_log_analyzer_mcp_server.model.LogEntry;
import com.ai_log_analyzer_mcp_server.model.LogSearchRequest;
import com.ai_log_analyzer_mcp_server.model.LokiQueryResponse;
import org.springframework.stereotype.Service;

import java.util.List;

@Service
public class LogSearchService {

    private final LokiClient lokiClient;
    private final LogEntryMapper mapper;

    public LogSearchService(LokiClient lokiClient, LogEntryMapper mapper){
        this.lokiClient = lokiClient;
        this.mapper=mapper;
    }

    public List<LogEntry> search(LogSearchRequest request) {

        validate(request);

        String logQl = buildLogQl(request);

        LokiQueryResponse lokiResponse = lokiClient.queryLogs(logQl, request.start(), request.end(), request.limit());

        return mapper.map(lokiResponse);
    }

    private void validate(LogSearchRequest request) {

        if (request == null) {
            throw new IllegalArgumentException(
                    "Search request cannot be null");
        }

        if (request.service() == null ||
                request.service().isBlank()) {
            throw new IllegalArgumentException(
                    "Service is required");
        }

        if (request.start() == null || request.end() == null) {
            throw new IllegalArgumentException(
                    "Start and end timestamps are required");
        }

        if (!request.start().isBefore(request.end())) {
            throw new IllegalArgumentException(
                    "Start must be before end");
        }

        if (request.limit() < 1 || request.limit() > 500) {
            throw new IllegalArgumentException(
                    "Limit must be between 1 and 500");
        }
    }

    private String buildLogQl(LogSearchRequest request) {

        StringBuilder query = new StringBuilder();

        query.append("{service=\"")
                .append(escapeLabelValue(request.service()))
                .append("\"}");

        if (request.level() != null &&
                !request.level().isBlank()) {

            query.append(" | json | level=\"")
                    .append(escapeLabelValue(request.level()))
                    .append("\"");
        }

        return query.toString();
    }

    private String escapeLabelValue(String value) {
        return value
                .replace("\\", "\\\\")
                .replace("\"", "\\\"");
    }
}
