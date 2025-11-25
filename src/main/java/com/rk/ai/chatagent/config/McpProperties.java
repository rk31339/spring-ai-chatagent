package com.rk.ai.chatagent.config;

import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.context.annotation.Configuration;

/**
 * Configuration properties for MCP client.
 * Maps to properties with prefix "mcp" in application.properties.
 */
@Configuration
@ConfigurationProperties(prefix = "mcp")
public class McpProperties {

    /**
     * MCP client implementation type.
     * Options:
     * - custom (default): Uses custom HTTP-based MCP client (compatible with Spring
     * AI 1.0.0-M4+)
     * - official: Uses Spring AI's official MCP client (requires Spring AI 2.0.0+)
     * - legacy: Uses the old configuration (not recommended)
     */
    private ClientType clientType = ClientType.CUSTOM;

    /**
     * Configuration for the MCP server connection
     */
    private Server server = new Server();

    /**
     * Enable/disable native function calling.
     * Set to false if your LLM doesn't support OpenAI function calling format.
     * When false, tools will be described in the system prompt instead.
     */
    private boolean enableFunctionCalling = true;

    /**
     * Require user confirmation before executing tools.
     * When true, tool calls will be intercepted and require user approval.
     */
    private boolean requireToolConfirmation = false;

    public ClientType getClientType() {
        return clientType;
    }

    public void setClientType(ClientType clientType) {
        this.clientType = clientType;
    }

    public Server getServer() {
        return server;
    }

    public void setServer(Server server) {
        this.server = server;
    }

    public boolean isEnableFunctionCalling() {
        return enableFunctionCalling;
    }

    public void setEnableFunctionCalling(boolean enableFunctionCalling) {
        this.enableFunctionCalling = enableFunctionCalling;
    }

    public boolean isRequireToolConfirmation() {
        return requireToolConfirmation;
    }

    public void setRequireToolConfirmation(boolean requireToolConfirmation) {
        this.requireToolConfirmation = requireToolConfirmation;
    }

    public static class Server {
        /**
         * URL of the MCP server endpoint
         */
        private String url = "http://127.0.0.1:9091/mcp";

        public String getUrl() {
            return url;
        }

        public void setUrl(String url) {
            this.url = url;
        }
    }

    public enum ClientType {
        /**
         * Custom HTTP-based MCP client implementation.
         * Compatible with Spring AI 1.0.0-M4 and later.
         * This is the recommended option for production use.
         */
        CUSTOM,

        /**
         * Official Spring AI MCP client implementation.
         * Requires Spring AI 2.0.0 or later.
         * Currently not recommended due to Spring AI 2.0.0-SNAPSHOT compatibility
         * issues.
         */
        OFFICIAL,

        /**
         * Legacy configuration (deprecated).
         * Use CUSTOM instead.
         */
        LEGACY
    }
}
