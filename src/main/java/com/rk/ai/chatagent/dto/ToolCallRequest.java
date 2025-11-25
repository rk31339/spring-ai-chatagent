package com.rk.ai.chatagent.dto;

import java.util.Map;

/**
 * Represents a pending tool call that requires user confirmation
 */
public class ToolCallRequest {
    private String requestId;
    private String toolName;
    private String description;
    private Map<String, Object> arguments;
    private long timestamp;

    public ToolCallRequest() {
    }

    public ToolCallRequest(String requestId, String toolName, String description, Map<String, Object> arguments) {
        this.requestId = requestId;
        this.toolName = toolName;
        this.description = description;
        this.arguments = arguments;
        this.timestamp = System.currentTimeMillis();
    }

    public String getRequestId() {
        return requestId;
    }

    public void setRequestId(String requestId) {
        this.requestId = requestId;
    }

    public String getToolName() {
        return toolName;
    }

    public void setToolName(String toolName) {
        this.toolName = toolName;
    }

    public String getDescription() {
        return description;
    }

    public void setDescription(String description) {
        this.description = description;
    }

    public Map<String, Object> getArguments() {
        return arguments;
    }

    public void setArguments(Map<String, Object> arguments) {
        this.arguments = arguments;
    }

    public long getTimestamp() {
        return timestamp;
    }

    public void setTimestamp(long timestamp) {
        this.timestamp = timestamp;
    }
}
