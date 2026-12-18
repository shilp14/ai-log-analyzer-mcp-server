package com.ai_log_analyzer_mcp_server.service;

import com.ai_log_analyzer_mcp_server.model.LogEntry;
import com.ai_log_analyzer_mcp_server.model.LokiQueryResponse;
import org.springframework.stereotype.Component;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.ObjectMapper;

import java.math.BigInteger;
import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;

@Component
public class LogEntryMapper {

    private static final BigInteger NANOS_PER_SECOND =
            BigInteger.valueOf(1_000_000_000L);

    private final ObjectMapper objectMapper;

    public LogEntryMapper(ObjectMapper objectMapper) {
        this.objectMapper = objectMapper;
    }

    public List<LogEntry> map(LokiQueryResponse response) {
        if (response == null || response.data() == null
                || response.data().result() == null) {
            return List.of();
        }

        List<LogEntry> entries = new ArrayList<>();

        for (var stream : response.data().result()) {
            Map<String, String> labels = stream.stream();

            for (List<String> value : stream.values()) {
                if (value == null || value.size() < 2) {
                    continue;
                }

                Instant timestamp = toInstant(value.get(0));
                String logLine = value.get(1);

                entries.add(toLogEntry(timestamp, labels, logLine));
            }
        }

        return entries;
    }

    private LogEntry toLogEntry(
            Instant timestamp,
            Map<String, String> labels,
            String logLine
    ) {
        try {
            JsonNode json = objectMapper.readTree(logLine);

            return new LogEntry(
                    timestamp,
                    labels.get("service"),
                    firstNonBlank(json, labels, "level"),
                    firstNonBlank(json, labels, "message", "msg"),
                    firstNonBlank(json, labels, "traceId", "trace_id"),
                    firstNonBlank(json, labels, "spanId", "span_id"),
                    labels
            );

        } catch (Exception exception) {
            // Some applications may emit plain-text logs.
            return new LogEntry(
                    timestamp,
                    labels.get("service"),
                    labels.get("level"),
                    logLine,
                    null,
                    null,
                    labels
            );
        }
    }

    private String firstNonBlank(
            JsonNode json,
            Map<String, String> labels,
            String... fields
    ) {
        for (String field : fields) {
            String value = json.path(field).asText(null);

            if (value != null && !value.isBlank()) {
                return value;
            }

            value = labels.get(field);

            if (value != null && !value.isBlank()) {
                return value;
            }
        }

        return null;
    }

    private Instant toInstant(String timestampNanos) {
        BigInteger nanos = new BigInteger(timestampNanos);
        BigInteger[] parts = nanos.divideAndRemainder(NANOS_PER_SECOND);

        return Instant.ofEpochSecond(
                parts[0].longValueExact(),
                parts[1].longValueExact()
        );
    }
}
