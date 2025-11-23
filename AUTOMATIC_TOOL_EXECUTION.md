# Automatic Tool Execution Guide

## Overview

The chat agent now supports **automatic tool execution** (also known as function calling). When you ask a question, the AI can:
1. **Identify** which MCP tools are needed to answer your question
2. **Automatically execute** those tools
3. **Use the results** to provide you with an answer

This is the core feature that makes the chat agent truly useful - it can actually perform actions and gather information, not just talk about them.

## How It Works

### Architecture

```
User Question
     │
     ▼
┌─────────────────────────────────────┐
│         ChatService                 │
│  (Registers MCP functions)          │
└────────────┬────────────────────────┘
             │
             ▼
┌─────────────────────────────────────┐
│      Spring AI ChatClient           │
│  • Receives user message            │
│  • Has access to registered tools   │
│  • AI model decides if tools needed │
└────────────┬────────────────────────┘
             │
             ▼
      ┌──────┴──────┐
      │             │
      ▼             ▼
  No tools    Tools needed
   needed          │
      │            ▼
      │      ┌───────────────────┐
      │      │ AI calls tool(s)  │
      │      │ automatically     │
      │      └─────────┬─────────┘
      │                │
      │                ▼
      │      ┌───────────────────┐
      │      │ Tool executes via │
      │      │  MCP client       │
      │      └─────────┬─────────┘
      │                │
      │                ▼
      │      ┌───────────────────┐
      │      │ Results sent back │
      │      │  to AI            │
      │      └─────────┬─────────┘
      │                │
      └────────┬───────┘
               │
               ▼
        ┌─────────────┐
        │ AI responds │
        │ to user     │
        └─────────────┘
```

### Implementation Details

**In ChatService.java (lines 41-60):**

```java
// Build ChatClient with MCP functions registered for automatic execution
ChatClient.Builder builder = chatClientBuilder
    .defaultSystem("You are a helpful assistant. You have access to tools...")

// Register all MCP functions for automatic tool calling
if (mcpFunctionRegistry != null && !mcpFunctionRegistry.isEmpty()) {
    for (Map.Entry<String, Function<String, String>> entry : mcpFunctionRegistry.entrySet()) {
        String functionName = entry.getKey();
        Function<String, String> function = entry.getValue();

        // Get tool metadata for description
        McpTool toolMetadata = mcpToolMetadata.get(functionName);
        String description = toolMetadata != null ?
            toolMetadata.getDescription() :
            "MCP tool: " + functionName;

        // Register function with Spring AI
        builder = builder.defaultFunction(functionName, description, function);
    }
}

this.chatClient = builder.build();
```

**What this does:**
1. Each MCP tool is registered as a "function" with Spring AI
2. The AI model receives information about available functions
3. When processing a user request, the AI can decide to call one or more functions
4. Spring AI automatically handles:
   - Calling the function with appropriate arguments
   - Passing the result back to the AI
   - The AI using the result to formulate a response

## Example Scenarios

### Example 1: Stock Price Query

**User asks:**
```
"What's the current stock price for AAPL?"
```

**What happens:**
1. AI receives the question
2. AI sees it has a `get_stock_price` tool available
3. AI automatically calls: `get_stock_price(symbol: "AAPL")`
4. MCP server executes the tool and returns: `{"price": 175.43, "currency": "USD"}`
5. AI receives the result
6. AI responds: "The current stock price for Apple (AAPL) is $175.43 USD."

**User sees:**
```
The current stock price for Apple (AAPL) is $175.43 USD.
```

### Example 2: Multi-Tool Execution

**User asks:**
```
"Compare the stock prices of AAPL and MSFT"
```

**What happens:**
1. AI identifies need for two tool calls
2. AI calls: `get_stock_price(symbol: "AAPL")` → Result: $175.43
3. AI calls: `get_stock_price(symbol: "MSFT")` → Result: $420.15
4. AI responds with comparison

**User sees:**
```
Here's the comparison:
- Apple (AAPL): $175.43 USD
- Microsoft (MSFT): $420.15 USD

Microsoft's stock is currently trading at $244.72 higher than Apple's.
```

### Example 3: No Tool Needed

**User asks:**
```
"What is the capital of France?"
```

**What happens:**
1. AI receives the question
2. AI knows the answer from its training data
3. AI determines no tools are needed
4. AI responds directly

**User sees:**
```
The capital of France is Paris.
```

## Testing Automatic Tool Execution

### Prerequisites

1. **MCP Server Running:**
   ```bash
   npx -y mcp-remote http://127.0.0.1:9091/mcp
   ```

2. **Application Running:**
   ```bash
   ./gradlew bootRun
   ```

3. **Check Logs:**
   Look for tool registration messages:
   ```
   INFO  Registering X MCP functions for automatic execution
   INFO  Registered MCP tool: <tool-name> - <description>
   INFO  ChatService initialized with X MCP tools available for automatic execution
   ```

### Test with cURL

1. **Send a chat message:**
   ```bash
   curl -X POST http://localhost:8090/api/chat \
     -H "Content-Type: application/json" \
     -d '{
       "sessionId": "test-session",
       "message": "What tools do you have available?"
     }'
   ```

2. **Ask a question that requires a tool:**
   ```bash
   curl -X POST http://localhost:8090/api/chat \
     -H "Content-Type: application/json" \
     -d '{
       "sessionId": "test-session",
       "message": "<question that matches your MCP tools>"
     }'
   ```

3. **Check application logs** for tool execution:
   ```
   DEBUG Calling MCP tool: <tool-name>
   DEBUG Tool arguments: {"arg1": "value1"}
   DEBUG Tool result: <result>
   ```

### Test with Web UI

1. Open browser: `http://localhost:8090`
2. Type a question that requires tool usage
3. Watch the AI automatically execute tools and provide results

## Monitoring Tool Execution

### Application Logs

Set debug logging to see detailed tool execution:

```properties
# application.properties
logging.level.com.rk.ai.chatagent=DEBUG
logging.level.org.springframework.ai=DEBUG
```

### What to Look For

**Successful tool execution:**
```
DEBUG Calling MCP tool: get_stock_price
DEBUG Tool arguments: {"symbol": "AAPL"}
DEBUG Tool result: {"price": 175.43, "currency": "USD"}
INFO  MCP tool executed successfully: get_stock_price
```

**Tool execution errors:**
```
ERROR Failed to execute MCP tool: get_stock_price
ERROR MCP server error: Connection refused
```

## Differences from Previous Implementation

### Before (Tool Description Only)

```java
// Old approach: Just describe tools in system message
String toolsSystemMessage = buildToolsSystemMessage();
this.chatClient = chatClientBuilder
    .defaultSystem(toolsSystemMessage)
    .build();
```

**Result:** AI could only *talk about* tools, not execute them.

**User:** "What's the stock price for AAPL?"
**AI:** "I have access to a get_stock_price tool that can retrieve stock prices, but I cannot execute it. You would need to call it yourself."

### After (Automatic Execution)

```java
// New approach: Register tools as executable functions
builder = builder.defaultFunction(functionName, description, function);
```

**Result:** AI automatically executes tools when needed.

**User:** "What's the stock price for AAPL?"
**AI:** *[Automatically calls get_stock_price("AAPL")]* "The current stock price for Apple (AAPL) is $175.43 USD."

## Configuration

### Enable/Disable Function Calling

Function calling is enabled by default when MCP tools are available. To control this behavior:

```java
// In ChatService.java
// To disable function calling, comment out the function registration loop:
/*
if (mcpFunctionRegistry != null && !mcpFunctionRegistry.isEmpty()) {
    // Function registration code
}
*/
```

### Function Calling Options

Spring AI supports various function calling options:

```java
// Example: Configure function calling behavior
ChatResponse response = chatClient.prompt()
    .messages(messages)
    .options(OpenAiChatOptions.builder()
        .withFunctionCallbacks(...)  // Specify which functions to use
        .build())
    .call()
    .chatResponse();
```

## Troubleshooting

### Tools Not Being Called

**Symptoms:**
- AI talks about having tools but doesn't execute them
- No tool execution logs

**Possible causes:**
1. Functions not registered properly
   - Check logs for "Registering X MCP functions for automatic execution"
2. MCP server not running
   - Check MCP server connection
3. AI model doesn't support function calling
   - Verify OpenAI-compatible model supports function calling

**Solutions:**
```bash
# 1. Check function registration in logs
grep "Registering.*functions" logs/application.log

# 2. Verify MCP server is accessible
curl http://127.0.0.1:9091/mcp/v1/tools

# 3. Test with a model known to support function calling
```

### Tool Execution Errors

**Symptoms:**
- Tool gets called but returns errors
- MCP client errors in logs

**Possible causes:**
1. MCP server not responding
2. Invalid tool arguments
3. Tool implementation errors

**Solutions:**
```bash
# Check MCP server logs
# Verify tool arguments match schema
# Test tool directly via MCP client
```

### Performance Issues

**Symptoms:**
- Slow response times
- Multiple tool calls taking too long

**Possible causes:**
1. MCP server latency
2. Multiple sequential tool calls
3. Large tool responses

**Solutions:**
- Optimize MCP server response time
- Consider tool call caching
- Implement async tool execution (future enhancement)

## Future Enhancements

### Planned Features

1. **Parallel Tool Execution:**
   - Execute multiple independent tools concurrently
   - Reduce total response time

2. **Tool Call Caching:**
   - Cache recent tool results
   - Avoid redundant MCP server calls

3. **Tool Call History:**
   - Track which tools were called
   - Provide transparency to users
   - Enable debugging and analytics

4. **Custom Tool Selection:**
   - Allow users to enable/disable specific tools
   - Control which tools are available per session

5. **Tool Call Limits:**
   - Prevent infinite loops
   - Set maximum tools per request
   - Implement rate limiting

## Summary

✅ **Automatic tool execution is now enabled**
✅ **AI can identify which tools to use**
✅ **Tools are executed automatically when needed**
✅ **Results are incorporated into AI responses**
✅ **Transparent to the user - tools just work**

The whole point of having this chat agent is to identify tools and execute them - and that's exactly what it does now!
