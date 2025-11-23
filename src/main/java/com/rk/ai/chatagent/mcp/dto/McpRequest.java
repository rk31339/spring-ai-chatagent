package com.rk.ai.chatagent.mcp.dto;

import com.fasterxml.jackson.annotation.JsonProperty;
import java.util.Map;

public class McpRequest {
    @JsonProperty("jsonrpc")
    private String jsonrpc = "2.0";
    private String method;
    private Object params;
    private int id;

    public McpRequest() {
        this.params = Map.of("capabilities", Map.of());
    }

    public McpRequest(String method, Object params, int id) {
        this.method = method;
        this.params = (params != null) ? params : Map.of("capabilities", Map.of());
        this.id = id;
    }

    public String getJsonrpc() {
        return jsonrpc;
    }

    public void setJsonrpc(String jsonrpc) {
        this.jsonrpc = jsonrpc;
    }

    public String getMethod() {
        return method;
    }

    public void setMethod(String method) {
        this.method = method;
    }

    public Object getParams() {
        return params;
    }

    public void setParams(Object params) {
        this.params = (params != null) ? params : Map.of("capabilities", Map.of());
    }

    public int getId() {
        return id;
    }

    public void setId(int id) {
        this.id = id;
    }
}
