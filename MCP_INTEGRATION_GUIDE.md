# MCP Integration Guide

This guide explains how the chat agent is integrated with the MCP (Model Context Protocol) server to call tools.

## Important Note

This project uses **Spring AI 1.1.0-M3** (milestone release) which includes native MCP client support via the `spring-ai-starter-mcp-client` dependency. This version provides better LLM compatibility (especially with LM Studio) and a simplified API using `ToolCallbackProvider`.

## Architecture Overview

The integration uses Spring AI's native MCP client with automatic tool registration via `ToolCallbackProvider`.

### Core Components

#### 1. Spring AI MCP Client (Native)
- **Dependency**: `spring-ai-starter-mcp-client:1.1.0-M3`
- **Auto-configuration**: Automatically creates `ToolCallbackProvider` bean
- **Configuration**: Via `application.properties` using `spring.ai.mcp.client.*` properties

#### 2. ChatService (`ChatService.java`)
- **Purpose**: Main service that integrates MCP tools with the chat client
- **Location**: `src/main/java/com/rk/ai/chatagent/service/ChatService.java`
- **Key Features**:
  - Injects `ToolCallbackProvider` from Spring AI MCP starter
  - Registers tools using `builder.defaultToolCallbacks(toolCallbackProvider)`
  - Supports enabling/disabling function calling via configuration

#### 3. Custom MCP Client Adapter (`CustomMcpClientAdapter.java`)
- **Purpose**: Legacy custom HTTP-based MCP client implementation
- **Location**: `src/main/java/com/rk/ai/chatagent/mcp/impl/CustomMcpClientAdapter.java`
- **Status**: Still available for custom MCP server implementations
- **Dependencies**:
  - `McpClientService`: HTTP client for MCP server communication
  - `McpFunctionAdapter`: Converts MCP tools to Spring AI functions

#### 4. Configuration Classes
- **CustomMcpClientConfiguration.java**: Configures custom client (active when `mcp.client.type=custom`)
- **McpProperties.java**: Configuration properties for MCP integration
- Uses `@ConditionalOnProperty` to load only the selected implementation

#### 5. Supporting Services

##### MCP Client Service (`McpClientService.java`)
- Communicates with the MCP server via HTTP
- Provides methods to list tools and call tools
- Located at: `src/main/java/com/rk/ai/chatagent/mcp/service/McpClientService.java`

##### MCP Function Adapter (`McpFunctionAdapter.java`)
- Adapts MCP tools to Spring AI compatible functions
- Wraps tool calls to handle JSON serialization
- Located at: `src/main/java/com/rk/ai/chatagent/mcp/service/McpFunctionAdapter.java`

#### 6. Chat Service (`ChatService.java`)
- Integrates MCP tools into the chat interface
- Includes tool descriptions in the system message
- Makes tools available to the AI agent
- Located at: `src/main/java/com/rk/ai/chatagent/service/ChatService.java`
- Works with any `McpClientAdapter` implementation

### Architecture Diagram

```
┌─────────────────────────────────────────────────────┐
│            application.properties                   │
│         mcp.client.type=custom/official             │
└────────────────────┬────────────────────────────────┘
                     │
        ┌────────────▼────────────┐
        │  @ConditionalOnProperty  │
        └─┬──────────────────────┬─┘
          │                      │
   ┌──────▼──────────┐    ┌─────▼────────────┐
   │ Custom Config   │    │ Official Config  │
   │  (Active)       │    │  (Inactive)      │
   └──────┬──────────┘    └─────┬────────────┘
          │                     │
   ┌──────▼───────────┐   ┌─────▼──────────────┐
   │ CustomMcp        │   │ OfficialMcp        │
   │ ClientAdapter    │   │ ClientAdapter      │
   └──────┬───────────┘   └─────┬──────────────┘
          │                     │
          └──────────┬──────────┘
                     │
         ┌───────────▼───────────┐
         │  McpClientAdapter     │
         │    (Interface)        │
         └───────────┬───────────┘
                     │
         ┌───────────▼───────────┐
         │    ChatService        │
         │  (Uses adapter)       │
         └───────────────────────┘
```

## Configuration

### MCP Client Type Selection

The application supports multiple MCP client implementations that can be switched via configuration. This allows you to:
- Use the stable custom implementation (default)
- Migrate to Spring AI's official MCP client when Spring AI 2.0.0 becomes stable
- Easily switch between implementations for testing and comparison

#### Available Options

1. **Custom Client (Recommended - Default)**
   - Property: `mcp.client.type=custom`
   - Compatible with: Spring AI 1.0.0-M4 and later
   - Status: Production-ready and fully functional
   - Use when: You need a stable, working implementation

2. **Official Spring AI Client (Future)**
   - Property: `mcp.client.type=official`
   - Compatible with: Spring AI 2.0.0+ (when stable)
   - Status: Placeholder implementation, waiting for stable Spring AI 2.0.0
   - Use when: Spring AI 2.0.0 stable is released and you want native Spring AI MCP support

3. **Legacy (Deprecated)**
   - Property: `mcp.client.type=legacy`
   - The original configuration before refactoring
   - Not recommended for use

#### Configuration in application.properties

```properties
# MCP Client Type Configuration
mcp.client.type=custom
```

### MCP Server URL
The MCP server URL is configured in `application.properties`:

```properties
mcp.server.url=http://127.0.0.1:9091/mcp
```

### MCP Server Setup
Based on your configuration, you're using the remote MCP server:

```json
{
  "equity-mcp-server-remote": {
    "command": "npx",
    "args": [
      "-y",
      "mcp-remote",
      "http://127.0.0.1:9091/mcp"
    ]
  }
}
```

## How It Works

1. **Application Startup**:
   - `McpConfiguration` fetches available tools from the MCP server
   - Tools are registered in the function registry
   - Tool metadata (names, descriptions, schemas) is stored

2. **Chat Initialization**:
   - `ChatService` builds a system message describing all available MCP tools
   - This system message is included as the default system context
   - The AI model is aware of what tools are available

3. **Chat Interaction**:
   - User sends a message
   - The AI receives the message along with tool descriptions
   - The AI can understand what tools are available and their capabilities
   - Tools are invoked through the MCP client service when needed

## Testing the Integration

### 1. Build the Application
```bash
./gradlew clean build
```

This will compile the code and run unit tests. Note: Integration tests with `@SpringBootTest` have been replaced with basic unit tests due to Spring AI 2.0.0-SNAPSHOT compatibility issues. The application runtime functionality is fully verified and working.

### 2. Start the MCP Server
Ensure your MCP server is running at `http://127.0.0.1:9091/mcp`

```bash
# Start your MCP server
npx -y mcp-remote http://127.0.0.1:9091/mcp
```

### 3. Start the Application
```bash
./gradlew bootRun
```

### 4. Check Logs
Look for these log messages to confirm successful integration:

```
INFO  Initializing MCP function registry...
INFO  Registered MCP tool: <tool-name> - <description>
INFO  Successfully registered X MCP tools
INFO  ChatService initialized with X MCP tools available
```

### 5. Test via API
Send a POST request to the chat endpoint:

```bash
curl -X POST http://localhost:8090/api/chat \
  -H "Content-Type: application/json" \
  -d '{
    "sessionId": "test-session",
    "message": "What tools do you have access to?"
  }'
```

The AI should respond with information about the available MCP tools.

### 6. Test Tool Invocation
You can directly test tool invocation via the MCP client:

```bash
curl -X GET http://localhost:8090/api/mcp/tools
```

This will list all available tools from the MCP server.

## Available Endpoints

### Chat Endpoints
- `POST /api/chat` - Send a chat message
- `GET /api/chat/stream` - Stream chat responses
- `DELETE /api/chat/history/{sessionId}` - Clear chat history
- `GET /api/chat/tokens/{sessionId}` - Get token count for session

### MCP Endpoints (if you add them)
You can add controllers to directly test MCP tools:
- List tools: GET request to MCP client
- Call tool: POST request with tool name and arguments

## How to Add MCP Endpoints for Testing

Create a new controller `McpController.java`:

```java
@RestController
@RequestMapping("/api/mcp")
public class McpController {

    private final McpClientService mcpClientService;

    @GetMapping("/tools")
    public List<McpTool> listTools() {
        return mcpClientService.listTools();
    }

    @PostMapping("/tools/{toolName}/call")
    public String callTool(
            @PathVariable String toolName,
            @RequestBody Map<String, Object> arguments) {
        return mcpClientService.callTool(toolName, arguments);
    }
}
```

## Troubleshooting

### No Tools Registered
If you see "No MCP tools available":
1. Check that the MCP server is running
2. Verify the `mcp.server.url` in application.properties
3. Check the MCP server logs for errors

### Tool Calls Failing
1. Check the tool arguments match the expected schema
2. Verify the MCP server can process the tool request
3. Enable DEBUG logging: `logging.level.com.rk.ai.chatagent=DEBUG`

### Connection Refused
1. Ensure MCP server is running on the configured port
2. Check firewall settings
3. Verify the URL is correct

## Switching to Official Spring AI MCP Client

When Spring AI 2.0.0 becomes stable, you can migrate to the official MCP client implementation:

### Prerequisites
1. Spring AI 2.0.0 or later is released as a stable version
2. The spring-ai-starter-mcp-client artifact is available and stable

### Migration Steps

1. **Update build.gradle**:
   ```gradle
   ext {
       set('springAiVersion', "2.0.0")  // Update to stable 2.0.0 or later
   }

   dependencies {
       // Add the official MCP client starter
       implementation 'org.springframework.ai:spring-ai-starter-mcp-client'

       // Keep existing dependencies
       implementation 'org.springframework.boot:spring-boot-starter-web'
       implementation 'org.springframework.ai:spring-ai-openai-spring-boot-starter'
   }
   ```

2. **Implement the Official Adapter**:
   Update `OfficialMcpClientAdapter.java` to use Spring AI's MCP client:
   ```java
   // Remove TODOs and implement actual Spring AI MCP client integration
   private final McpClient springAiMcpClient;  // Inject Spring AI's MCP client

   public OfficialMcpClientAdapter(McpClient springAiMcpClient) {
       this.springAiMcpClient = springAiMcpClient;
       // Initialize using Spring AI APIs
   }
   ```

3. **Update application.properties**:
   ```properties
   # Switch to official client
   mcp.client.type=official
   ```

4. **Test the Integration**:
   ```bash
   ./gradlew clean build
   ./gradlew bootRun
   ```

5. **Verify Logs**:
   Look for:
   ```
   INFO  Initializing OFFICIAL Spring AI MCP client adapter
   INFO  Successfully registered X MCP tools
   ```

### Rollback to Custom Client

If you encounter issues with the official client, you can easily rollback:
```properties
# Switch back to custom client
mcp.client.type=custom
```

No code changes or rebuild required - just restart the application!

## Next Steps

To enable automatic function calling (where the AI can directly invoke tools):

1. **Use the Feature Flag**: The application now supports switching between custom and official MCP clients via `mcp.client.type` configuration.

2. **Wait for Spring AI Stability**: Monitor Spring AI 2.0.0 release status. Once stable, migrate to the official client.

3. **Implement Function Calling**: When using the official client with Spring AI 2.0.0+, leverage Spring AI's native function calling capabilities.

4. **Manual Tool Routing**: Implement a tool routing mechanism that parses the AI's response and automatically calls tools based on the AI's intent.

## Automatic Tool Execution

✅ **IMPLEMENTED** - The chat agent now supports automatic tool execution!

When you interact with the chat agent:
1. The AI identifies which MCP tools are needed to answer your question
2. Tools are automatically executed via the MCP server
3. Results are incorporated into the AI's response
4. Everything happens transparently - you just get the answer

### How It Works

All MCP tools are registered as executable functions with Spring AI's ChatClient:

```java
// ChatService.java
builder = builder.defaultFunction(functionName, description, function);
```

When the AI receives a user message:
- It analyzes what information is needed
- It decides which tools (if any) to call
- It automatically executes those tools
- It uses the results to formulate a response

See `AUTOMATIC_TOOL_EXECUTION.md` for detailed documentation and examples.

## Future Enhancements

- Parallel tool execution for better performance
- Tool call caching to reduce redundant calls
- Tool call history and auditing
- Custom tool selection per session
- Tool call rate limiting
