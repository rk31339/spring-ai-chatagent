package com.rk.ai.chatagent.mcp.service;

import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.rk.ai.chatagent.mcp.dto.*;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.web.reactive.function.client.WebClient;
import reactor.core.publisher.Mono;

import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.atomic.AtomicInteger;

@Service
public class McpClientService {

    private static final Logger logger = LoggerFactory.getLogger(McpClientService.class);

    private final WebClient webClient;
    private final ObjectMapper objectMapper;
    private final AtomicInteger requestIdCounter = new AtomicInteger(0);
    private String sessionId;

    @Value("${mcp.server.url:http://127.0.0.1:9091/mcp}")
    private String mcpServerUrl;

    public McpClientService(WebClient.Builder webClientBuilder, ObjectMapper objectMapper) {
        this.webClient = webClientBuilder
                .defaultHeader("Content-Type", "application/json")
                .defaultHeader("Accept", "text/event-stream, application/json")
                .build();
        this.objectMapper = objectMapper;
    }

    private void initializeSession() {
        if (this.sessionId != null) {
            return;
        }

        logger.info("Initializing MCP session with server: {}", mcpServerUrl);
        try {
            // Send initialize request to get a valid session ID
            // We must provide a dummy session ID and specific Accept headers to satisfy the
            // server's checks
            McpRequest initRequest = new McpRequest("initialize",
                    Map.of(
                            "protocolVersion", "2024-11-05",
                            "capabilities", Map.of(),
                            "clientInfo", Map.of("name", "spring-ai-chatagent", "version", "1.0.0")),
                    generateRequestId());

            String jsonRequest = objectMapper.writeValueAsString(initRequest);
            logger.debug("Sending Initialize request: {}", jsonRequest);

            var responseEntity = webClient.post()
                    .uri(mcpServerUrl)
                    .header("Mcp-Session-Id", "init-session") // Dummy ID to pass validation
                    .header("Accept", "text/event-stream, application/json")
                    .bodyValue(initRequest)
                    .retrieve()
                    .toEntity(String.class) // We need headers, body is less important here
                    .block();

            if (responseEntity != null) {
                String newSessionId = responseEntity.getHeaders().getFirst("Mcp-Session-Id");
                if (newSessionId != null && !newSessionId.isEmpty()) {
                    this.sessionId = newSessionId;
                    logger.info("MCP Session initialized. Session ID: {}", this.sessionId);
                } else {
                    logger.warn("MCP Server did not return a Session ID");
                }
            }
        } catch (Exception e) {
            logger.error("Failed to initialize MCP session", e);
        }
    }

    public List<McpTool> listTools() {
        initializeSession();
        try {
            McpRequest request = new McpRequest("tools/list", Map.of(), generateRequestId());

            // Log the actual JSON being sent
            String jsonRequest = objectMapper.writeValueAsString(request);
            logger.debug("Sending MCP request: {}", jsonRequest);

            // Log full HTTP request details
            logger.debug(
                    "MCP Request Headers: Content-Type=application/json, Accept=application/json, Mcp-Session-Id={}",
                    sessionId);
            logger.debug("MCP Request URL: {}", mcpServerUrl);

            logger.info("Fetching tools from MCP server: {}", mcpServerUrl);

            var requestSpec = webClient.post()
                    .uri(mcpServerUrl)
                    .bodyValue(request);

            if (sessionId != null) {
                requestSpec.header("Mcp-Session-Id", sessionId);
            }

            // Read as SSE stream
            List<String> events = requestSpec
                    .retrieve()
                    .bodyToFlux(
                            new org.springframework.core.ParameterizedTypeReference<org.springframework.http.codec.ServerSentEvent<String>>() {
                            })
                    .map(sse -> sse.data())
                    .collectList()
                    .block();

            if (events == null || events.isEmpty()) {
                logger.warn("No events returned from MCP server");
                return List.of();
            }

            // Assuming the first event contains the response
            String jsonResponse = events.get(0);
            logger.debug("Received SSE data: {}", jsonResponse);

            McpResponse<ToolsListResponse> response = objectMapper.readValue(jsonResponse,
                    new TypeReference<McpResponse<ToolsListResponse>>() {
                    });

            if (response == null || response.getResult() == null) {
                logger.warn("No tools returned from MCP server");
                return List.of();
            }

            if (response.getError() != null) {
                logger.error("Error from MCP server: {}", response.getError().getMessage());
                return List.of();
            }

            List<McpTool> tools = response.getResult().getTools();
            logger.info("Successfully fetched {} tools from MCP server", tools != null ? tools.size() : 0);
            return tools != null ? tools : List.of();

        } catch (Exception e) {
            logger.error("Failed to list tools from MCP server", e);
            // If session is invalid, maybe reset it?
            this.sessionId = null;
            return List.of();
        }
    }

    public String callTool(String toolName, Map<String, Object> arguments) {
        initializeSession();
        try {
            CallToolParams params = new CallToolParams(toolName, arguments);
            McpRequest request = new McpRequest("tools/call", params, generateRequestId());

            // Log the actual JSON being sent
            String jsonRequest = objectMapper.writeValueAsString(request);
            logger.debug("Sending MCP request: {}", jsonRequest);

            // Log full HTTP request details
            logger.debug(
                    "MCP Request Headers: Content-Type=application/json, Accept=application/json, Mcp-Session-Id={}",
                    sessionId);
            logger.debug("MCP Request URL: {}", mcpServerUrl);

            logger.info("Calling MCP tool: {} with arguments: {}", toolName, arguments);

            var requestSpec = webClient.post()
                    .uri(mcpServerUrl)
                    .bodyValue(request);

            if (sessionId != null) {
                requestSpec.header("Mcp-Session-Id", sessionId);
            }

            // Read as SSE stream
            List<String> events = requestSpec
                    .retrieve()
                    .bodyToFlux(
                            new org.springframework.core.ParameterizedTypeReference<org.springframework.http.codec.ServerSentEvent<String>>() {
                            })
                    .map(sse -> sse.data())
                    .collectList()
                    .block();

            if (events == null || events.isEmpty()) {
                return "Error: No response from MCP server";
            }

            String jsonResponse = events.get(0);
            McpResponse<CallToolResult> response = objectMapper.readValue(jsonResponse,
                    new TypeReference<McpResponse<CallToolResult>>() {
                    });

            if (response == null) {
                return "Error: No response from MCP server";
            }

            if (response.getError() != null) {
                logger.error("Error calling tool {}: {}", toolName, response.getError().getMessage());
                return "Error: " + response.getError().getMessage();
            }

            CallToolResult result = response.getResult();
            if (result == null || result.getContent() == null || result.getContent().isEmpty()) {
                return "No content returned from tool";
            }

            // Extract text from content
            StringBuilder resultText = new StringBuilder();
            for (CallToolResult.Content content : result.getContent()) {
                if ("text".equals(content.getType())) {
                    resultText.append(content.getText());
                }
            }

            String toolResult = resultText.toString();
            logger.info("Tool {} returned: {}", toolName, toolResult);
            return toolResult;

        } catch (Exception e) {
            logger.error("Failed to call tool: " + toolName, e);
            this.sessionId = null;
            return "Error calling tool: " + e.getMessage();
        }
    }

    private int generateRequestId() {
        return requestIdCounter.incrementAndGet();
    }
}
