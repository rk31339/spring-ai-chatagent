package com.rk.ai.chatagent.config;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.rk.ai.chatagent.mcp.McpClientAdapter;
import com.rk.ai.chatagent.mcp.dto.McpTool;
import com.rk.ai.chatagent.mcp.impl.CustomMcpClientAdapter;
import com.rk.ai.chatagent.mcp.service.McpClientService;
import com.rk.ai.chatagent.mcp.service.McpFunctionAdapter;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

import java.util.Map;
import java.util.function.Function;

/**
 * Configuration for custom MCP client implementation.
 * This configuration is active when mcp.client.type=custom (default).
 *
 * The custom implementation uses our own HTTP client to communicate with
 * the MCP server. This is compatible with Spring AI 1.0.0-M4 and later.
 */
@Configuration
@ConditionalOnProperty(
    name = "mcp.client.type",
    havingValue = "custom",
    matchIfMissing = true  // Default to custom if not specified
)
public class CustomMcpClientConfiguration {

    private static final Logger logger = LoggerFactory.getLogger(CustomMcpClientConfiguration.class);

    @Bean
    public McpClientAdapter mcpClientAdapter(
            McpClientService mcpClientService,
            McpFunctionAdapter functionAdapter) {
        logger.info("Initializing CUSTOM MCP client adapter");
        return new CustomMcpClientAdapter(mcpClientService, functionAdapter);
    }

    /**
     * Provides the MCP function registry bean for backwards compatibility.
     * This allows existing code to autowire Map<String, Function<String, String>>.
     */
    @Bean
    public Map<String, Function<String, String>> mcpFunctionRegistry(McpClientAdapter adapter) {
        return adapter.getFunctionRegistry();
    }

    /**
     * Provides the MCP tool metadata bean for backwards compatibility.
     * This allows existing code to autowire Map<String, McpTool>.
     */
    @Bean
    public Map<String, McpTool> mcpToolMetadata(McpClientAdapter adapter) {
        return adapter.getToolMetadata();
    }

    @Bean
    public ObjectMapper objectMapper() {
        return new ObjectMapper();
    }
}
