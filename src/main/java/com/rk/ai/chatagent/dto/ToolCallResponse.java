package com.rk.ai.chatagent.dto;

/**
 * Response for tool call approval/rejection
 */
public class ToolCallResponse {
    private String requestId;
    private boolean approved;
    private String result;
    private String error;

    public ToolCallResponse() {
    }

    public ToolCallResponse(String requestId, boolean approved) {
        this.requestId = requestId;
        this.approved = approved;
    }

    public String getRequestId() {
        return requestId;
    }

    public void setRequestId(String requestId) {
        this.requestId = requestId;
    }

    public boolean isApproved() {
        return approved;
    }

    public void setApproved(boolean approved) {
        this.approved = approved;
    }

    public String getResult() {
        return result;
    }

    public void setResult(String result) {
        this.result = result;
    }

    public String getError() {
        return error;
    }

    public void setError(String error) {
        this.error = error;
    }
}
