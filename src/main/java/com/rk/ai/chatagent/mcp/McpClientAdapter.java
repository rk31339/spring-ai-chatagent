package com.rk.ai.chatagent.mcp;

import com.rk.ai.chatagent.mcp.dto.McpTool;

import java.util.List;
import java.util.Map;
import java.util.function.Function;

/**
 * Abstraction for MCP client implementations.
 * Allows switching between custom and official Spring AI MCP client implementations.
 */
public interface McpClientAdapter {

    /**
     * Get the registry of MCP functions that can be called.
     * The map keys are tool names, and values are functions that execute the tool.
     *
     * @return Map of tool name to function
     */
    Map<String, Function<String, String>> getFunctionRegistry();

    /**
     * Get metadata for all available MCP tools.
     * This includes tool descriptions, input schemas, etc.
     *
     * @return Map of tool name to tool metadata
     */
    Map<String, McpTool> getToolMetadata();

    /**
     * List all available tools from the MCP server.
     *
     * @return List of available tools
     */
    List<McpTool> listTools();

    /**
     * Call a specific MCP tool with the given arguments.
     *
     * @param toolName The name of the tool to call
     * @param arguments The arguments to pass to the tool
     * @return The result of the tool execution
     */
    String callTool(String toolName, Map<String, Object> arguments);
}
