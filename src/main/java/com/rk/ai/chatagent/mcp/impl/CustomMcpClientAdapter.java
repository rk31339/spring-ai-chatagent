package com.rk.ai.chatagent.mcp.impl;

import com.rk.ai.chatagent.mcp.McpClientAdapter;
import com.rk.ai.chatagent.mcp.dto.McpTool;
import com.rk.ai.chatagent.mcp.service.McpClientService;
import com.rk.ai.chatagent.mcp.service.McpFunctionAdapter;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.function.Function;

/**
 * Custom implementation of MCP client using our own HTTP client.
 * This is the implementation currently in use with Spring AI 1.0.0-M4.
 */
public class CustomMcpClientAdapter implements McpClientAdapter {

    private static final Logger logger = LoggerFactory.getLogger(CustomMcpClientAdapter.class);

    private final McpClientService mcpClientService;
    private final McpFunctionAdapter functionAdapter;
    private final Map<String, Function<String, String>> functionRegistry;
    private final Map<String, McpTool> toolMetadata;

    public CustomMcpClientAdapter(McpClientService mcpClientService, McpFunctionAdapter functionAdapter) {
        this.mcpClientService = mcpClientService;
        this.functionAdapter = functionAdapter;
        this.functionRegistry = new HashMap<>();
        this.toolMetadata = new HashMap<>();

        initializeTools();
    }

    private void initializeTools() {
        logger.info("Initializing custom MCP client adapter...");

        try {
            List<McpTool> tools = mcpClientService.listTools();

            if (tools.isEmpty()) {
                logger.warn("No MCP tools available. Please ensure the MCP server is running at the configured URL.");
                return;
            }

            for (McpTool tool : tools) {
                // Register function
                Function<String, String> function = functionAdapter.createFunction(tool);
                functionRegistry.put(tool.getName(), function);

                // Store metadata
                toolMetadata.put(tool.getName(), tool);

                logger.info("Registered MCP tool: {} - {}", tool.getName(), tool.getDescription());
            }

            logger.info("Successfully registered {} MCP tools", functionRegistry.size());

        } catch (Exception e) {
            logger.error("Failed to initialize custom MCP client adapter. MCP tools will not be available.", e);
        }
    }

    @Override
    public Map<String, Function<String, String>> getFunctionRegistry() {
        return functionRegistry;
    }

    @Override
    public Map<String, McpTool> getToolMetadata() {
        return toolMetadata;
    }

    @Override
    public List<McpTool> listTools() {
        return mcpClientService.listTools();
    }

    @Override
    public String callTool(String toolName, Map<String, Object> arguments) {
        return mcpClientService.callTool(toolName, arguments);
    }
}
