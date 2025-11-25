package com.rk.ai.chatagent.dto;

import java.util.List;

/**
 * Extended chat response that includes pending tool calls
 */
public class ChatResponseWithTools extends ChatResponse {
    private List<ToolCallRequest> pendingToolCalls;
    private boolean requiresConfirmation;

    public ChatResponseWithTools(String message) {
        super(message);
        this.requiresConfirmation = false;
    }

    public List<ToolCallRequest> getPendingToolCalls() {
        return pendingToolCalls;
    }

    public void setPendingToolCalls(List<ToolCallRequest> pendingToolCalls) {
        this.pendingToolCalls = pendingToolCalls;
        this.requiresConfirmation = pendingToolCalls != null && !pendingToolCalls.isEmpty();
    }

    public boolean isRequiresConfirmation() {
        return requiresConfirmation;
    }

    public void setRequiresConfirmation(boolean requiresConfirmation) {
        this.requiresConfirmation = requiresConfirmation;
    }
}
