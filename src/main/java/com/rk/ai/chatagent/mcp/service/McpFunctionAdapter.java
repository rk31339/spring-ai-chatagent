package com.rk.ai.chatagent.mcp.service;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.rk.ai.chatagent.mcp.dto.McpTool;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Component;

import java.util.Map;
import java.util.function.Function;

@Component
public class McpFunctionAdapter {

    private static final Logger logger = LoggerFactory.getLogger(McpFunctionAdapter.class);

    private final McpClientService mcpClientService;
    private final ObjectMapper objectMapper;

    public McpFunctionAdapter(McpClientService mcpClientService, ObjectMapper objectMapper) {
        this.mcpClientService = mcpClientService;
        this.objectMapper = objectMapper;
    }

    /**
     * Creates a Spring AI compatible function that proxies calls to the MCP server
     */
    public Function<String, String> createFunction(McpTool tool) {
        return (String argumentsJson) -> {
            try {
                logger.info("Executing MCP tool: {} with arguments: {}", tool.getName(), argumentsJson);

                // Parse arguments from JSON string to Map
                @SuppressWarnings("unchecked")
                Map<String, Object> arguments = objectMapper.readValue(argumentsJson, Map.class);

                // Call the MCP tool
                String result = mcpClientService.callTool(tool.getName(), arguments);

                logger.info("MCP tool {} completed with result: {}", tool.getName(), result);
                return result;

            } catch (JsonProcessingException e) {
                logger.error("Failed to parse arguments for tool: " + tool.getName(), e);
                return "Error: Invalid arguments format - " + e.getMessage();
            } catch (Exception e) {
                logger.error("Error executing MCP tool: " + tool.getName(), e);
                return "Error: " + e.getMessage();
            }
        };
    }
}
