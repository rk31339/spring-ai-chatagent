package com.rk.ai.chatagent.config;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.rk.ai.chatagent.mcp.McpClientAdapter;
import com.rk.ai.chatagent.mcp.dto.McpTool;
import com.rk.ai.chatagent.mcp.impl.OfficialMcpClientAdapter;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

import java.util.Map;
import java.util.function.Function;

/**
 * Configuration for official Spring AI MCP client implementation.
 * This configuration is active when mcp.client.type=official.
 *
 * IMPORTANT: This requires Spring AI 2.0.0+ with spring-ai-starter-mcp-client
 * dependency.
 *
 * Prerequisites:
 * 1. Update build.gradle to use Spring AI 2.0.0 or later (when stable)
 * 2. Add dependency: implementation
 * 'org.springframework.ai:spring-ai-starter-mcp-client'
 * 3. Set mcp.client.type=official in application.properties
 *
 * Current Status: Spring AI 2.0.0-SNAPSHOT has critical compatibility issues.
 * Wait for stable 2.0.0 release before using this configuration.
 */
@Configuration
@ConditionalOnProperty(name = "mcp.client.type", havingValue = "official", matchIfMissing = false)
public class OfficialMcpClientConfiguration {

    private static final Logger logger = LoggerFactory.getLogger(OfficialMcpClientConfiguration.class);

    @Bean
    public McpClientAdapter mcpClientAdapter() {
        logger.info("Initializing OFFICIAL Spring AI MCP client adapter");
        logger.warn("Official MCP client requires Spring AI 2.0.0+ (currently using 1.0.0-M4)");
        logger.warn("The adapter will return empty data until you upgrade and complete the implementation");
        return new OfficialMcpClientAdapter();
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
