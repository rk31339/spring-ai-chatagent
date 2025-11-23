package com.rk.ai.chatagent.config;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.rk.ai.chatagent.mcp.dto.McpTool;
import com.rk.ai.chatagent.mcp.service.McpClientService;
import com.rk.ai.chatagent.mcp.service.McpFunctionAdapter;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.function.Function;

/**
 * Legacy MCP configuration - replaced by CustomMcpClientConfiguration.
 * This configuration is disabled by default. Use mcp.client.type property instead.
 */
@Configuration
@ConditionalOnProperty(name = "mcp.client.type", havingValue = "legacy", matchIfMissing = false)
public class McpConfiguration {

    private static final Logger logger = LoggerFactory.getLogger(McpConfiguration.class);

    /**
     * Creates a registry of MCP tools as Spring AI compatible functions
     */
    @Bean
    public Map<String, Function<String, String>> mcpFunctionRegistry(
            McpClientService mcpClientService,
            McpFunctionAdapter functionAdapter) {

        logger.info("Initializing MCP function registry...");

        Map<String, Function<String, String>> functionRegistry = new HashMap<>();

        try {
            // Fetch available tools from MCP server
            List<McpTool> tools = mcpClientService.listTools();

            if (tools.isEmpty()) {
                logger.warn("No MCP tools available. Please ensure the MCP server is running at the configured URL.");
                return functionRegistry;
            }

            // Register each tool as a Spring AI function
            for (McpTool tool : tools) {
                Function<String, String> function = functionAdapter.createFunction(tool);
                functionRegistry.put(tool.getName(), function);
                logger.info("Registered MCP tool: {} - {}", tool.getName(), tool.getDescription());
            }

            logger.info("Successfully registered {} MCP tools", functionRegistry.size());

        } catch (Exception e) {
            logger.error("Failed to initialize MCP function registry. MCP tools will not be available.", e);
        }

        return functionRegistry;
    }

    /**
     * Creates a map of MCP tool metadata (descriptions and schemas)
     */
    @Bean
    public Map<String, McpTool> mcpToolMetadata(McpClientService mcpClientService) {
        logger.info("Initializing MCP tool metadata...");

        Map<String, McpTool> toolMetadata = new HashMap<>();

        try {
            List<McpTool> tools = mcpClientService.listTools();

            for (McpTool tool : tools) {
                toolMetadata.put(tool.getName(), tool);
                logger.debug("Stored metadata for tool: {}", tool.getName());
            }

            logger.info("Successfully stored metadata for {} tools", toolMetadata.size());

        } catch (Exception e) {
            logger.error("Failed to initialize MCP tool metadata.", e);
        }

        return toolMetadata;
    }

    @Bean
    public ObjectMapper objectMapper() {
        return new ObjectMapper();
    }
}
