package com.ai_log_analyzer_mcp_server;

import com.ai_log_analyzer_mcp_server.client.LokiClient;
import com.ai_log_analyzer_mcp_server.model.LokiQueryResponse;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;

import java.time.Duration;
import java.time.Instant;

import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

@SpringBootTest
class AiLogAnalyzerMcpServerApplicationTests {

	@Autowired
	LokiClient lokiClient;
	@Test
	void contextLoads() {
	}

	@Test
	public void  testLoki(){
		Instant end = Instant.now();
		Instant start = end.minus(Duration.ofMinutes(30));

		LokiQueryResponse response = lokiClient.queryLogs(
				"{service=\"ai-service\"}",
				start,
				end,
				100
		);

		assertNotNull(response);
		//assertTrue(response.status().equals(200));
	}

}
