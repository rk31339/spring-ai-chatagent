package com.rk.ai.chatagent.service;

import com.rk.ai.chatagent.dto.ToolCallRequest;
import com.rk.ai.chatagent.mcp.McpClientAdapter;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;

import java.util.*;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Service to manage pending tool calls that require user confirmation
 */
@Service
public class ToolConfirmationService {
    private static final Logger logger = LoggerFactory.getLogger(ToolConfirmationService.class);

    // Session ID -> List of pending tool calls
    private final Map<String, List<ToolCallRequest>> pendingCalls = new ConcurrentHashMap<>();

    private final McpClientAdapter mcpClientAdapter;

    public ToolConfirmationService(McpClientAdapter mcpClientAdapter) {
        this.mcpClientAdapter = mcpClientAdapter;
    }

    /**
     * Store a pending tool call for user confirmation
     */
    public String storePendingCall(String sessionId, String toolName, String description,
            Map<String, Object> arguments) {
        String requestId = UUID.randomUUID().toString();
        ToolCallRequest request = new ToolCallRequest(requestId, toolName, description, arguments);

        pendingCalls.computeIfAbsent(sessionId, k -> new ArrayList<>()).add(request);

        logger.info("Stored pending tool call: {} for session: {}", toolName, sessionId);
        return requestId;
    }

    /**
     * Get all pending tool calls for a session
     */
    public List<ToolCallRequest> getPendingCalls(String sessionId) {
        return pendingCalls.getOrDefault(sessionId, Collections.emptyList());
    }

    /**
     * Execute an approved tool call
     */
    public String executeToolCall(String sessionId, String requestId) {
        List<ToolCallRequest> calls = pendingCalls.get(sessionId);
        if (calls == null) {
            throw new IllegalStateException("No pending calls for session: " + sessionId);
        }

        ToolCallRequest request = calls.stream()
                .filter(r -> r.getRequestId().equals(requestId))
                .findFirst()
                .orElseThrow(() -> new IllegalArgumentException("Tool call request not found: " + requestId));

        try {
            logger.info("Executing approved tool call: {} with args: {}", request.getToolName(),
                    request.getArguments());

            // Execute the tool via MCP client
            String result = mcpClientAdapter.callTool(request.getToolName(), request.getArguments());

            // Remove from pending
            calls.remove(request);
            if (calls.isEmpty()) {
                pendingCalls.remove(sessionId);
            }

            logger.info("Tool call executed successfully: {}", request.getToolName());
            return result;

        } catch (Exception e) {
            logger.error("Error executing tool call: " + request.getToolName(), e);
            throw new RuntimeException("Failed to execute tool: " + e.getMessage(), e);
        }
    }

    /**
     * Reject a tool call
     */
    public void rejectToolCall(String sessionId, String requestId) {
        List<ToolCallRequest> calls = pendingCalls.get(sessionId);
        if (calls == null) {
            return;
        }

        calls.removeIf(r -> r.getRequestId().equals(requestId));
        if (calls.isEmpty()) {
            pendingCalls.remove(sessionId);
        }

        logger.info("Tool call rejected: {}", requestId);
    }

    /**
     * Clear all pending calls for a session
     */
    public void clearPendingCalls(String sessionId) {
        pendingCalls.remove(sessionId);
        logger.info("Cleared all pending tool calls for session: {}", sessionId);
    }
}
