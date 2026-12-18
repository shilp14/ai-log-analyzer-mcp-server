package com.ai_log_analyzer_mcp_server.model;

import java.util.List;
import java.util.Map;

public record LokiQueryResponse(String status, LokiData data) {

    public record LokiData(String resultType,
                           List<LokiStream> result){}
    public record LokiStream(Map<String, String> stream, List<List<String>> values){}
}
