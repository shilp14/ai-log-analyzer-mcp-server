package com.ai_log_analyzer_mcp_server.client;

import com.ai_log_analyzer_mcp_server.config.LokiProperties;
import com.ai_log_analyzer_mcp_server.model.LokiQueryResponse;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestClient;
import org.springframework.web.util.UriComponentsBuilder;

import java.net.URI;
import java.time.Instant;

@Component
public class LokiClient {
    private final RestClient lokiRestClient;
    private final LokiProperties properties;

    public LokiClient(
            RestClient lokiRestClient,
            LokiProperties properties) {
        this.lokiRestClient = lokiRestClient;
        this.properties = properties;
    }

    public LokiQueryResponse queryLogs(
            String query,
            Instant start,
            Instant end,
            int limit) {

        if (limit < 1 || limit > properties.maxResults()) {
            throw new IllegalArgumentException(
                    "Invalid log result limit");
        }

        if (!start.isBefore(end)) {
            throw new IllegalArgumentException(
                    "Start must be before end");
        }

        URI uri = UriComponentsBuilder
                .fromUriString(properties.baseUrl())
                .path("/loki/api/v1/query_range")
                .queryParam("query", "{logql}")
                .queryParam("start", "{start}")
                .queryParam("end", "{end}")
                .queryParam("limit", "{limit}")
                .queryParam("direction", "BACKWARD")
                .encode()
                .buildAndExpand(
                        query,
                        start.toString(),
                        end.toString(),
                        limit
                )
                .toUri();

        return lokiRestClient.get()
                .uri(uri)
                .retrieve()
                .body(LokiQueryResponse.class);


    }

}
