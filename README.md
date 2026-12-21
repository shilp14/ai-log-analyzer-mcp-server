# AI Log Analyzer MCP Server

An MCP (Model Context Protocol) server that exposes application-log investigation capabilities to AI agents. It provides a standard tool interface for querying logs from Grafana Loki, allowing an MCP-compatible client or agent to retrieve operational evidence during troubleshooting and root-cause analysis.

> **Project status:** The server has been brought up locally, Keycloak authentication has been configured, and the `mcp_health` tool has been verified. Loki log-search integration is being developed and validated. Update the tool list and examples below as the implementation evolves.

## Overview

The MCP server acts as a bridge between an AI agent and the observability stack:

1. An MCP client connects to the server using the Streamable HTTP transport.
2. The client authenticates using a JWT issued by Keycloak.
3. The agent discovers the tools exposed by the MCP server.
4. The agent invokes a log-search tool when it needs operational evidence.
5. The MCP server queries Loki and returns matching log data to the client.
6. The agent uses the returned evidence to explain errors and investigate possible root causes.

The MCP server retrieves evidence; the agent is responsible for reasoning over that evidence. The agent should distinguish observed facts from hypotheses and should not invent log entries, trace IDs, or system events.

## Architecture

```text
+-------------------------+
| AI Agent / MCP Client   |
| (e.g. Spring AI client) |
+------------+------------+
             |
             | Streamable HTTP + Bearer JWT
             v
+-------------------------+
| AI Log Analyzer         |
| MCP Server              |
|                         |
| - MCP tool registration |
| - JWT resource security |
| - Tool input validation |
| - Loki client           |
+------------+------------+
             |
             | LogQL HTTP API
             v
+-------------------------+
| Grafana Loki            |
| Log storage and queries |
+-------------------------+

             ^
             |
+------------+------------+
| Keycloak                |
| Realm: ai-log-analyzer  |
| Issues access tokens    |
+-------------------------+
```

## Technology stack

| Component | Purpose |
|---|---|
| Java / Spring Boot | Application runtime and dependency injection |
| Spring AI MCP | MCP server and tool exposure |
| MCP Streamable HTTP | Client-to-server communication |
| Spring Security OAuth2 Resource Server | JWT validation |
| Keycloak | Local identity provider and token issuer |
| Grafana Loki | Log storage and LogQL queries |

Confirm the exact dependency versions in the project's Gradle or Maven build file.

## Local development configuration

The current local setup uses the following values:

| Setting | Local value |
|---|---|
| MCP server port | `8082` |
| MCP endpoint | `/mcp` |
| MCP server name | `ai-log-analyzer-mcp` |
| Server version | `1.0.0` |
| Transport | `STREAMABLE` |
| Keycloak realm | `ai-log-analyzer` |
| Keycloak issuer | `http://localhost:8180/realms/ai-log-analyzer` |
| Expected audience / client ID | `ai-log-analyzer-mcp` |
| Loki URL | `http://localhost:3100` |
| Loki request timeout | `10s` |
| Maximum log results | `500` |

These are local-development values, not production defaults.

## Prerequisites

- Java version compatible with the project's build configuration.
- Docker and Docker Compose.
- A running Keycloak instance with the `ai-log-analyzer` realm configured.
- A Keycloak client configured to issue tokens accepted by this resource server.
- A running Grafana Loki instance reachable at `http://localhost:3100`.
- Gradle or the project's configured build wrapper.

## Configuration

Configure the application using `application.yml` and/or environment variables. The following is an illustrative configuration shape; align property names with the configuration classes in the repository.

```yaml
server:
  port: 8082

spring:
  application:
    name: ai-log-analyzer-mcp-server

  security:
    oauth2:
      resourceserver:
        jwt:
          issuer-uri: http://localhost:8180/realms/ai-log-analyzer

# Illustrative application properties. Use the exact property
# names defined by the project's @ConfigurationProperties classes.
mcp:
  server:
    name: ai-log-analyzer-mcp
    version: 1.0.0
    protocol: STREAMABLE

loki:
  url: http://localhost:3100
  timeout: 10s
  max-results: 500
```

Do not commit client secrets, signing keys, production tokens, or other credentials. Supply secrets through environment variables or a secret manager.

## Authentication

The MCP server is configured as an OAuth 2.0 Resource Server. Keycloak issues access tokens, and Spring Security validates incoming bearer tokens.

Expected local issuer:

```text
http://localhost:8180/realms/ai-log-analyzer
```

Expected audience/client identifier:

```text
ai-log-analyzer-mcp
```

High-level request flow:

1. Obtain an access token from the configured Keycloak realm using the appropriate client and grant.
2. Send the token as `Authorization: Bearer <access-token>` when connecting to the MCP endpoint.
3. The resource server validates the token's signature, issuer, expiry, and configured audience requirements.
4. Requests with missing or invalid tokens are rejected.

The exact token request depends on the Keycloak client's access type, enabled grant types, and client authentication settings. Keep client credentials out of source control.

## MCP endpoint and tools

### MCP endpoint

```text
POST http://localhost:8082/mcp
```

The endpoint uses the configured Streamable HTTP transport. MCP clients should use an MCP-compatible client implementation rather than treating this endpoint as an ordinary REST controller.

### Health tool

The `mcp_health` tool provides a basic health response for the MCP server.

Example response observed during local verification:

```json
{
  "status": "UP",
  "service": "ai-log-analyzer-mcp-server"
}
```

### Log search tool

The server is being extended with a log-search tool (identified in the implementation as `LOG_SEARCH` / `search_logs`). Its purpose is to query Loki using a LogQL expression and return matching log entries.

A representative Loki query for error logs is:

```logql
{service="ai-service"} | json | level="ERROR"
```

Important Loki considerations:

- Log queries must be executed as range queries when using Loki's range-query API.
- A label selector must match labels that actually exist in the stored streams.
- The `| json` stage parses JSON fields; filters such as `level="ERROR"` only work when the parsed field exists and has the expected value.
- Use a bounded time range and result limit to avoid unnecessarily large responses.
- An empty result is not proof that the service has no errors. Verify the label selector, time range, stream labels, and parsed field names.

Check the current tool annotation and input model in the source code for the exact accepted arguments and defaults.

## Running locally

1. Start the local infrastructure (Keycloak and Loki) using the Docker Compose setup in the repository or its infrastructure directory.
2. Confirm Keycloak is reachable and the `ai-log-analyzer` realm is available.
3. Confirm Loki is reachable:

   ```bash
   curl http://localhost:3100/ready
   ```

4. Build and run the MCP server using the repository's build wrapper. For Gradle projects, the typical commands are:

   ```bash
   ./gradlew clean build
   ./gradlew bootRun
   ```

5. Confirm the application starts on port `8082`.
6. Obtain a valid Keycloak access token and connect an MCP client to `http://localhost:8082/mcp`.

If the project uses a different Gradle task, profile, or startup command, follow the checked-in build configuration.

## Testing

Run the project's automated tests:

```bash
./gradlew test
```

Useful manual checks:

- Verify the Keycloak discovery endpoint and token issuance.
- Verify that an unauthenticated MCP request is rejected.
- Verify that a valid token is accepted.
- Initialize an MCP session using an MCP-compatible client.
- List the available tools and confirm `mcp_health` is present.
- Invoke `mcp_health` and verify the response.
- Test log search against a known Loki time range and a label selector confirmed to exist in Loki.
- Test invalid input, empty results, Loki timeouts, and authentication failures.

For MCP protocol checks, use an MCP Inspector or the MCP client already used by this project. Ensure the client sends the headers required by the selected transport and protocol version.

## Troubleshooting

| Symptom | Things to check |
|---|---|
| `401 Unauthorized` | Token expiry, issuer, signature, audience validation, and `Authorization` header |
| `invalid_client` from Keycloak | Client ID, client authentication mode, secret, and enabled grant type |
| MCP client initialization fails | MCP endpoint, transport configuration, protocol compatibility, and required `Accept` headers |
| Loki returns no log entries | Actual stream labels, query time range, LogQL syntax, and parsed JSON field names |
| Loki rejects an instant query | Use the range-query API for log queries |
| Loki query variable expansion error | Check how the query string is passed through the HTTP client; avoid unintended template or URI-variable expansion |
| Loki request times out | Loki availability, network access, timeout configuration, and query scope |

## Security notes

- Never commit Keycloak client secrets or access tokens.
- Use HTTPS and appropriately managed secrets outside local development.
- Validate issuer and audience; do not disable JWT validation to work around authentication errors.
- Apply authorization rules so only permitted clients/users can invoke sensitive tools.
- Validate and constrain LogQL input, time ranges, and result limits.
- Avoid returning secrets, personal data, or unnecessary sensitive log fields to the LLM.
- Log tool invocations and failures without logging bearer tokens or sensitive payloads.

## Suggested next steps

- Complete and verify the Loki `search_logs` tool end to end through the MCP client.
- Add input validation for service, severity, time range, and result limit.
- Return structured log results with timestamps, labels, and message fields.
- Add tests for empty results, malformed queries, timeouts, and partial Loki failures.
- Add correlation support using trace IDs and related log events.
- Add authorization scopes/roles for tool access.
- Document the exact tool schemas and sample MCP requests once they are stable.

## Project structure

The exact repository layout should be documented from the source tree. A typical separation for this service is:

```text
ai-log-analyzer-mcp-server/
├── src/
│   ├── main/
│   │   ├── java/
│   │   │   └── .../
│   │   │       ├── config/       # MCP, security, and Loki configuration
│   │   │       ├── tools/        # MCP tool implementations
│   │   │       ├── client/       # Loki HTTP client
│   │   │       ├── model/        # Request and response models
│   │   │       └── ...           # Application entry point and services
│   │   └── resources/
│   │       └── application.yml
│   └── test/
├── docker-compose.yml            # If maintained in this repository
├── build.gradle                  # Or the project's actual build file
└── README.md
```

This is a suggested layout, not a claim about the current source tree. Replace it with the actual package and file names when finalizing the repository documentation.
